import assert from 'node:assert/strict';
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { detect, prepare } from './release-tools.mjs';

const repoRoot = path.resolve(fileURLToPath(new URL('..', import.meta.url)));
const tmpParent = path.join(repoRoot, '.tmp');
mkdirSync(tmpParent, { recursive: true });
const root = mkdtempSync(path.join(tmpParent, 'release-tools-test-'));

function write(rel, text) {
  const file = path.join(root, rel);
  mkdirSync(path.dirname(file), { recursive: true });
  writeFileSync(file, text, 'utf8');
}

try {
  write('scripts/release-tools.mjs', readFileSync(path.join(repoRoot, 'scripts/release-tools.mjs')));
  write('site/index.html', readFileSync(path.join(repoRoot, 'site/index.html'), 'utf8'));
  write('README.md', [
    '| Android 正式版 | 2.0.4 (24) | `com.superreader.app` | [old](site/downloads/old.apk) |',
    '| Android 预览版 | 2.0.4-preview1 (44) | `com.superreader.app.preview` | [old](site/downloads/old.apk) |',
    '开发版 2.0.4-dev1 (48) 不对外发布'
  ].join('\n'));
  write('CHANGELOG.md', '# 更新日志\n\n日期均为北京时间。\n\n## 2026-12-22\n\n### 旧版本\n\n- 旧说明\n');
  write('app/build.gradle', `productFlavors {\n official {\n versionCode 24\n versionName "2.0.4"\n }\n preview {\n versionCode 44\n versionName "2.0.4-preview1"\n }\n dev {\n versionCode 48\n versionName "2.0.4-dev1"\n }\n lab {\n versionCode 9015\n versionName "0.1.0-lab15"\n }\n}\n`);
  const manifest = {
    schemaVersion: 1,
    updatedAt: '2026-12-22T23:27:07+08:00',
    channels: {
      stable: {
        packageName: 'com.superreader.app',
        latest: { versionName: '2.0.4', versionCode: 24, file: 'downloads/SuperReader-2.0.4.apk', sizeBytes: 10, sha256: 'a'.repeat(64), notes: ['旧版'], minSdk: 26, minAndroid: '8.0', experimental: true, buildId: 'old', builtAt: 1, releasedAt: '2026-12-22T23:27:07+08:00' },
        history: []
      },
      preview: {
        packageName: 'com.superreader.app.preview',
        latest: { versionName: '2.0.4-preview1', versionCode: 44, file: 'downloads/SuperReader-2.0.4-preview1.apk', sizeBytes: 10, sha256: 'b'.repeat(64), notes: ['旧预览'], minSdk: 26, minAndroid: '8.0', experimental: true, buildId: 'old', builtAt: 1, releasedAt: '2026-12-22T23:27:07+08:00' },
        history: []
      }
    }
  };
  write('site/data/releases.json', JSON.stringify(manifest, null, 2));
  write('official.apk', 'fake-stable-apk');
  write('preview.apk', 'fake-preview-apk');

  let info = detect(root);
  assert.equal(info.stableChanged, false);
  assert.equal(info.previewChanged, false);

  write('app/build.gradle', `productFlavors {\n official {\n versionCode 25\n versionName "2.0.5"\n }\n preview {\n versionCode 45\n versionName "2.0.5-preview1"\n }\n dev {\n versionCode 49\n versionName "2.0.5-dev1"\n }\n lab {\n versionCode 9016\n versionName "0.1.0-lab16"\n }\n}\n`);
  info = detect(root);
  assert.equal(info.stableChanged, true);
  assert.equal(info.previewChanged, true);

  const result = prepare(root, {
    'official-apk': path.join(root, 'official.apk'),
    'preview-apk': path.join(root, 'preview.apk'),
    'build-id': 'gha-test-1',
    'built-at': '1800000000000'
  });
  assert.equal(result.released, true);
  assert.equal(result.stable.versionCode, 25);
  assert.equal(result.preview.versionCode, 45);
  assert.equal(result.stable.tag, 'v2.0.5');
  assert.equal(result.preview.tag, 'v2.0.5-preview1');

  const updated = JSON.parse(readFileSync(path.join(root, 'site/data/releases.json'), 'utf8'));
  assert.equal(updated.channels.stable.latest.versionName, '2.0.5');
  assert.equal(updated.channels.stable.latest.versionCode, 25);
  assert.equal(updated.channels.stable.history[0].versionName, '2.0.4');
  assert.equal(updated.channels.preview.latest.versionName, '2.0.5-preview1');
  assert.equal(updated.channels.preview.latest.versionCode, 45);
  assert.equal(updated.channels.preview.history[0].versionName, '2.0.4-preview1');
  const stableFile = path.join(root, 'site', updated.channels.stable.latest.file);
  assert.equal(readFileSync(stableFile, 'utf8'), 'fake-stable-apk');

  const html = readFileSync(path.join(root, 'site/index.html'), 'utf8');
  assert.ok(html.includes('<span class="js-version">2.0.5</span>'));
  assert.ok(html.includes('<span class="js-version">2.0.5-preview1</span>'));
  assert.ok(html.includes('<dd class="js-code">25</dd>'));
  assert.ok(html.includes('<dd class="js-code">45</dd>'));
  assert.ok(html.includes('href="downloads/SuperReader-2.0.5.apk"'));
  assert.ok(html.includes('<span class="js-stable-file">SuperReader-2.0.5.apk</span>'));
  assert.ok(html.includes('<span class="js-preview-file">SuperReader-2.0.5-preview1.apk</span>'));
  assert.ok(html.includes(updated.channels.stable.latest.sha256));
  assert.ok(html.includes('正式版最新：2.0.5 (25)'));
  const readme = readFileSync(path.join(root, 'README.md'), 'utf8');
  assert.ok(readme.includes('| Android 正式版 | 2.0.5 (25) |'));
  assert.ok(readme.includes('(site/downloads/SuperReader-2.0.5.apk)'));
  assert.ok(readme.includes('开发版 2.0.5-dev1 (49)'));
  const changelog = readFileSync(path.join(root, 'CHANGELOG.md'), 'utf8');
  assert.ok(changelog.includes('Android 正式版 2.0.5 (25)'));
  assert.ok(changelog.includes('Android 预览版 2.0.5-preview1 (45)'));

  // 空跑/重复执行应识别为没有新版本，不覆盖已发布版本。
  info = detect(root);
  assert.equal(info.stableChanged, false);
  assert.equal(info.previewChanged, false);
  console.log('release-tools tests passed');
} finally {
  rmSync(root, { recursive: true, force: true });
}
