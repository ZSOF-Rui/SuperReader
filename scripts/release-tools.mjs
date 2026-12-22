import { createHash } from 'node:crypto';
import { execFileSync } from 'node:child_process';
import {
  appendFileSync,
  copyFileSync,
  existsSync,
  mkdirSync,
  readFileSync,
  statSync,
  writeFileSync
} from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const SCRIPT_ROOT = path.resolve(fileURLToPath(new URL('..', import.meta.url)));
const SIGNING_NOTE = '本版本由 GitHub Actions 自动构建与发布（Android Debug 测试签名）；请核对 SHA-256。';
const CHANNEL_LABEL = { stable: '正式版', preview: '预览版' };

function parseArgs(argv) {
  const cmd = argv[0];
  const options = { _: [] };
  for (let i = 1; i < argv.length; i += 1) {
    const token = argv[i];
    if (token.startsWith('--')) {
      const key = token.slice(2);
      const next = argv[i + 1];
      if (!next || next.startsWith('--')) {
        options[key] = true;
      } else {
        options[key] = next;
        i += 1;
      }
    } else {
      options._.push(token);
    }
  }
  return { cmd, options };
}

function parseGradle(root) {
  const text = readFileSync(path.join(root, 'app', 'build.gradle'), 'utf8');
  const result = {};
  for (const flavor of ['official', 'preview', 'dev', 'lab']) {
    const block = text.match(new RegExp(`\\b${flavor}\\s*\\{\\s*\\n([\\s\\S]*?)\\n\\s*\\}`));
    if (!block) throw new Error(`app/build.gradle 缺少 ${flavor} flavor`);
    const versionCode = Number(block[1].match(/versionCode\s+(\d+)/)?.[1]);
    const versionName = block[1].match(/versionName\s+"([^"]+)"/)?.[1];
    if (!Number.isInteger(versionCode) || !versionName) {
      throw new Error(`app/build.gradle 的 ${flavor} 版本字段不完整`);
    }
    result[flavor] = { versionCode, versionName };
  }
  return result;
}

function manifestPath(root) {
  return path.join(root, 'site', 'data', 'releases.json');
}

function loadManifest(root) {
  return JSON.parse(readFileSync(manifestPath(root), 'utf8'));
}

function sha256File(file) {
  return createHash('sha256').update(readFileSync(file)).digest('hex');
}

function checkChannelBump(gradle, latest) {
  const code = gradle.versionCode;
  const currentCode = Number(latest.versionCode);
  const currentName = String(latest.versionName);
  if (code < currentCode) {
    throw new Error(`版本号回退：当前 ${gradle.versionName} (${code}) 低于已发布 ${currentName} (${currentCode})`);
  }
  if (code === currentCode && gradle.versionName !== currentName) {
    throw new Error(`versionCode 未递增但 versionName 变了：${currentName} → ${gradle.versionName}`);
  }
  if (code > currentCode && gradle.versionName === currentName) {
    throw new Error(`versionName 未变化但 versionCode 递增：${currentName} (${currentCode} → ${code})`);
  }
  return code > currentCode;
}

export function detect(root) {
  const gradle = parseGradle(root);
  const manifest = loadManifest(root);
  const stable = manifest.channels?.stable?.latest;
  const preview = manifest.channels?.preview?.latest;
  if (!stable || !preview) throw new Error('releases.json 缺少 stable/preview latest');
  const stableChanged = checkChannelBump(gradle.official, stable);
  const previewChanged = checkChannelBump(gradle.preview, preview);
  return {
    gradle,
    stableChanged,
    previewChanged,
    stable: gradle.official,
    preview: gradle.preview,
    dev: gradle.dev,
    lab: gradle.lab
  };
}

function extractChangelogNotes(root, versionName) {
  const file = path.join(root, 'CHANGELOG.md');
  if (!existsSync(file)) return [];
  const lines = readFileSync(file, 'utf8').split(/\r?\n/);
  const start = lines.findIndex((line) => /^###\s/.test(line) && line.includes(versionName));
  if (start < 0) return [];
  const notes = [];
  for (let i = start + 1; i < lines.length; i += 1) {
    const line = lines[i];
    if (/^##+\s/.test(line)) break;
    const bullet = line.match(/^\s*-\s+(.+)$/);
    if (bullet) notes.push(bullet[1].trim());
  }
  return notes;
}

function extractGitLogNotes(root, previousVersionName) {
  const tag = `v${previousVersionName}`;
  let output = '';
  try {
    output = execFileSync(
      'git',
      ['-C', root, 'log', `${tag}..HEAD`, '--no-merges', '--pretty=format:%s'],
      { encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'] }
    );
  } catch {
    try {
      output = execFileSync(
        'git',
        ['-C', root, 'log', '-12', '--no-merges', '--pretty=format:%s'],
        { encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'] }
      );
    } catch {
      return [];
    }
  }
  return output
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => line && !/^chore\(release\):/i.test(line))
    .slice(0, 12);
}

function buildNotes(root, versionName, previousVersionName) {
  let notes = extractChangelogNotes(root, versionName);
  if (notes.length === 0) notes = extractGitLogNotes(root, previousVersionName);
  if (notes.length === 0) notes = [`版本更新到 ${versionName}`];
  notes = [...new Set(notes.map((note) => note.trim()).filter(Boolean))];
  if (!notes.includes(SIGNING_NOTE)) notes.push(SIGNING_NOTE);
  return notes;
}

function formatReleasedAt(builtAt) {
  // GitHub runner 以 UTC 运行；站点统一显示北京时间（UTC+8）。
  return new Date(builtAt + 8 * 60 * 60 * 1000).toISOString().replace(/\.\d{3}Z$/, '+08:00');
}

function escapeHtml(value) {
  return String(value)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;');
}

function replaceSequential(html, pattern, replacements, label) {
  let index = 0;
  const next = html.replace(pattern, (...match) => {
    if (index >= replacements.length) throw new Error(`${label}: 占位数量多于预期 ${replacements.length}`);
    const value = replacements[index];
    index += 1;
    return typeof value === 'function' ? value(...match) : value;
  });
  if (index !== replacements.length) {
    throw new Error(`${label}: 预期 ${replacements.length} 个占位，实际 ${index} 个`);
  }
  return next;
}

function replaceAllCount(html, pattern, replacement, label, expected) {
  let count = 0;
  const next = html.replace(pattern, (...args) => {
    count += 1;
    return typeof replacement === 'function' ? replacement(...args) : replacement;
  });
  if (count !== expected) throw new Error(`${label}: 预期 ${expected} 个占位，实际 ${count} 个`);
  return next;
}

function summaryOf(entry) {
  return (entry.notes || []).slice(0, 3).join('；');
}

function basename(file) {
  return String(file).split('/').pop();
}

export function updateIndexHtml(html, manifest) {
  const stable = manifest.channels.stable.latest;
  const preview = manifest.channels.preview.latest;
  const entries = [stable, preview];
  let next = html;
  next = replaceSequential(
    next,
    /<span class="js-version">[^<]*<\/span>/g,
    entries.map((entry) => `<span class="js-version">${escapeHtml(entry.versionName)}</span>`),
    'js-version'
  );
  next = replaceSequential(
    next,
    /<dd class="js-code">[^<]*<\/dd>/g,
    entries.map((entry) => `<dd class="js-code">${entry.versionCode}</dd>`),
    'js-code'
  );
  next = replaceSequential(
    next,
    /<dd class="js-size">[^<]*<\/dd>/g,
    entries.map((entry) => `<dd class="js-size">${(entry.sizeBytes / 1048576).toFixed(1)} MB</dd>`),
    'js-size'
  );
  next = replaceSequential(
    next,
    /<dd class="js-date">[^<]*<\/dd>/g,
    entries.map((entry) => `<dd class="js-date">${String(entry.releasedAt).slice(0, 10)}</dd>`),
    'js-date'
  );
  next = replaceSequential(
    next,
    /<p class="js-release-summary">[^<]*<\/p>/g,
    entries.map((entry) => `<p class="js-release-summary">${escapeHtml(summaryOf(entry))}</p>`),
    'js-release-summary'
  );
  next = replaceSequential(
    next,
    /class="btn btn-primary js-download" href="downloads\/SuperReader-[^"]+\.apk"/g,
    entries.map((entry) => `class="btn btn-primary js-download" href="${escapeHtml(entry.file)}"`),
    'js-download'
  );
  next = replaceSequential(
    next,
    /class="btn btn-quiet copy-sha" type="button" data-sha="[^"]+"/g,
    entries.map((entry) => `class="btn btn-quiet copy-sha" type="button" data-sha="${entry.sha256}"`),
    'copy-sha'
  );
  next = replaceSequential(
    next,
    /<code class="js-sha">[^<]+<\/code>/g,
    entries.map((entry) => `<code class="js-sha">${entry.sha256}</code>`),
    'js-sha'
  );
  next = replaceAllCount(
    next,
    /<span class="js-stable-file">[^<]+<\/span>/g,
    `<span class="js-stable-file">${escapeHtml(basename(stable.file))}</span>`,
    'js-stable-file',
    2
  );
  next = replaceAllCount(
    next,
    /<span class="js-preview-file">[^<]+<\/span>/g,
    `<span class="js-preview-file">${escapeHtml(basename(preview.file))}</span>`,
    'js-preview-file',
    1
  );
  next = replaceAllCount(
    next,
    /<span class="js-stable-version">[^<]*<\/span>/g,
    `<span class="js-stable-version">${escapeHtml(stable.versionName)}</span>`,
    'js-stable-version',
    2
  );
  next = replaceAllCount(
    next,
    /<span class="js-stable-code">[^<]*<\/span>/g,
    `<span class="js-stable-code">${stable.versionCode}</span>`,
    'js-stable-code',
    3
  );
  next = replaceAllCount(
    next,
    /<span class="js-preview-version">[^<]*<\/span>/g,
    `<span class="js-preview-version">${escapeHtml(preview.versionName)}</span>`,
    'js-preview-version',
    0
  );
  next = replaceAllCount(
    next,
    /<span class="js-preview-code">[^<]*<\/span>/g,
    `<span class="js-preview-code">${preview.versionCode}</span>`,
    'js-preview-code',
    0
  );
  next = replaceAllCount(
    next,
    /id="channel-hint">[^<]*</g,
    `id="channel-hint">正式版最新：${escapeHtml(stable.versionName)} (${stable.versionCode}) · 预览版最新：${escapeHtml(preview.versionName)} (${preview.versionCode})<`,
    'channel-hint',
    1
  );
  return next;
}

function updateReadme(root, manifest, gradle) {
  const file = path.join(root, 'README.md');
  if (!existsSync(file)) return;
  const stable = manifest.channels.stable.latest;
  const preview = manifest.channels.preview.latest;
  let text = readFileSync(file, 'utf8');
  text = text.replace(
    /^\| Android 正式版 \|.*$/m,
    `| Android 正式版 | ${stable.versionName} (${stable.versionCode}) | \`com.superreader.app\` | [${basename(stable.file)}](site/${stable.file}) |`
  );
  text = text.replace(
    /^\| Android 预览版 \|.*$/m,
    `| Android 预览版 | ${preview.versionName} (${preview.versionCode}) | \`com.superreader.app.preview\` | [${basename(preview.file)}](site/${preview.file}) |`
  );
  text = text.replace(
    /开发版 \d+\.\d+\.\d+-dev\d+ \(\d+\)/g,
    `开发版 ${gradle.dev.versionName} (${gradle.dev.versionCode})`
  );
  writeFileSync(file, text, 'utf8');
}

function updateChangelog(root, channelResults, releasedAt) {
  const file = path.join(root, 'CHANGELOG.md');
  if (!existsSync(file)) return;
  let text = readFileSync(file, 'utf8');
  const sections = [];
  for (const channel of ['stable', 'preview']) {
    const entry = channelResults[channel];
    if (!entry.changed) continue;
    if (new RegExp(`^###\\s+[^\\n]*${entry.versionName.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}`, 'm').test(text)) continue;
    const bullets = entry.notes.map((note) => `- ${note}`).join('\n');
    sections.push(
      `### Android ${CHANNEL_LABEL[channel]} ${entry.versionName} (${entry.versionCode})\n\n${bullets}\n`
    );
  }
  if (sections.length === 0) return;
  const date = releasedAt.slice(0, 10);
  const block = `## ${date}（GitHub Actions 自动发布）\n\n${sections.join('\n')}\n`;
  const firstRelease = text.search(/^##\s/m);
  if (firstRelease < 0) {
    text = `${text.trimEnd()}\n\n${block}`;
  } else {
    text = `${text.slice(0, firstRelease)}${block}${text.slice(firstRelease)}`;
  }
  writeFileSync(file, text, 'utf8');
}

function writeGithubOutputs(values) {
  const output = process.env.GITHUB_OUTPUT;
  if (!output) return;
  const lines = [];
  for (const [key, value] of Object.entries(values)) {
    lines.push(`${key}=${value}`);
  }
  appendFileSync(output, `${lines.join('\n')}\n`, 'utf8');
}

export function prepare(root, options) {
  const info = detect(root);
  const manifest = loadManifest(root);
  const buildId = String(options['build-id'] || '').trim();
  const builtAt = Number(options['built-at']);
  if (!buildId) throw new Error('缺少 --build-id');
  if (!Number.isFinite(builtAt) || builtAt <= 0) throw new Error('缺少有效的 --built-at');
  const releasedAt = formatReleasedAt(builtAt);
  const releaseDir = path.join(root, '.release');
  mkdirSync(releaseDir, { recursive: true });
  const apkOptions = { stable: options['official-apk'], preview: options['preview-apk'] };
  const results = {};

  for (const channel of ['stable', 'preview']) {
    const changed = channel === 'stable' ? info.stableChanged : info.previewChanged;
    const version = channel === 'stable' ? info.stable : info.preview;
    const oldLatest = manifest.channels[channel].latest;
    if (!changed) {
      results[channel] = {
        changed: false,
        tag: `v${oldLatest.versionName}`,
        versionName: oldLatest.versionName,
        versionCode: oldLatest.versionCode,
        file: oldLatest.file,
        sha256: oldLatest.sha256,
        sizeBytes: oldLatest.sizeBytes
      };
      continue;
    }
    const apkPath = apkOptions[channel];
    if (!apkPath || !existsSync(apkPath)) {
      throw new Error(`${channel}: 构建 APK 不存在：${apkPath}`);
    }
    const file = `downloads/SuperReader-${version.versionName}.apk`;
    const target = path.join(root, 'site', file);
    mkdirSync(path.dirname(target), { recursive: true });
    copyFileSync(apkPath, target);
    const notes = buildNotes(root, version.versionName, oldLatest.versionName);
    const nextLatest = {
      versionName: version.versionName,
      versionCode: version.versionCode,
      releasedAt,
      file,
      sizeBytes: statSync(target).size,
      sha256: sha256File(target),
      minSdk: oldLatest.minSdk ?? 26,
      minAndroid: oldLatest.minAndroid ?? '8.0',
      experimental: oldLatest.experimental ?? true,
      notes,
      buildId,
      builtAt
    };
    const history = (manifest.channels[channel].history || [])
      .filter((entry) => entry.versionCode !== nextLatest.versionCode);
    manifest.channels[channel].history = [oldLatest, ...history];
    manifest.channels[channel].latest = nextLatest;
    const notesFile = `.release/${channel}-notes.md`;
    writeFileSync(
      path.join(root, notesFile),
      `## 卡阅 ${nextLatest.versionName} (${nextLatest.versionCode}) ${CHANNEL_LABEL[channel]}\n\n` +
        `${notes.map((note) => `- ${note}`).join('\n')}\n`,
      'utf8'
    );
    const sumFile = `.release/SHA256SUMS.${channel}`;
    writeFileSync(path.join(root, sumFile), `${nextLatest.sha256}  ${basename(file)}\n`, 'ascii');
    results[channel] = {
      changed: true,
      tag: `v${nextLatest.versionName}`,
      versionName: nextLatest.versionName,
      versionCode: nextLatest.versionCode,
      file,
      sumFile,
      notesFile,
      sha256: nextLatest.sha256,
      sizeBytes: nextLatest.sizeBytes,
      prerelease: channel === 'preview'
    };
  }

  const anyChanged = results.stable.changed || results.preview.changed;
  const metadata = {
    released: anyChanged,
    buildId,
    builtAt,
    releasedAt,
    ...results
  };
  if (!anyChanged) {
    writeFileSync(path.join(releaseDir, 'metadata.json'), `${JSON.stringify(metadata, null, 2)}\n`, 'utf8');
    return metadata;
  }

  manifest.updatedAt = releasedAt;
  writeFileSync(manifestPath(root), `${JSON.stringify(manifest, null, 2)}\n`, 'utf8');

  const indexPath = path.join(root, 'site', 'index.html');
  const html = readFileSync(indexPath, 'utf8');
  writeFileSync(indexPath, updateIndexHtml(html, manifest), 'utf8');
  updateReadme(root, manifest, info.gradle);
  const changedEntries = {};
  for (const channel of ['stable', 'preview']) {
    changedEntries[channel] = {
      ...results[channel],
      notes: results[channel].changed
        ? buildNotes(root, results[channel].versionName, manifest.channels[channel].history[0].versionName)
        : []
    };
  }
  updateChangelog(root, changedEntries, releasedAt);
  writeFileSync(path.join(releaseDir, 'metadata.json'), `${JSON.stringify(metadata, null, 2)}\n`, 'utf8');
  return metadata;
}

function main() {
  const { cmd, options } = parseArgs(process.argv.slice(2));
  const root = options.root ? path.resolve(options.root) : SCRIPT_ROOT;
  if (cmd === 'detect') {
    const info = detect(root);
    const output = {
      stable_changed: String(info.stableChanged),
      preview_changed: String(info.previewChanged),
      stable_version: info.stable.versionName,
      stable_code: info.stable.versionCode,
      preview_version: info.preview.versionName,
      preview_code: info.preview.versionCode,
      dev_version: info.dev.versionName,
      dev_code: info.dev.versionCode,
      lab_version: info.lab.versionName,
      lab_code: info.lab.versionCode
    };
    if (options['github-output']) writeGithubOutputs(output);
    console.log(JSON.stringify(output, null, 2));
    return;
  }
  if (cmd === 'prepare') {
    const metadata = prepare(root, options);
    if (options['github-output']) {
      writeGithubOutputs({
        released: String(metadata.released),
        stable_changed: String(metadata.stable.changed),
        preview_changed: String(metadata.preview.changed)
      });
    }
    console.log(JSON.stringify(metadata, null, 2));
    return;
  }
  console.error('用法：node scripts/release-tools.mjs detect|prepare [选项]');
  process.exitCode = 2;
}

if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  try {
    main();
  } catch (error) {
    console.error(`release-tools: ${error.message}`);
    process.exitCode = 1;
  }
}
