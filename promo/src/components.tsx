import React, { type CSSProperties, type ReactNode } from "react";
import {
  AbsoluteFill,
  Img,
  interpolate,
  OffthreadVideo,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
} from "remotion";
import { colors, fontFamily, monoFamily, numberFamily } from "./theme";
import { clamp, sceneOpacity } from "./anim";

export const Background: React.FC = () => (
  <AbsoluteFill style={{ backgroundColor: colors.canvas, overflow: "hidden" }}>
    <div
      style={{
        position: "absolute",
        width: 980,
        height: 980,
        right: -300,
        top: -380,
        borderRadius: "50%",
        background:
          "radial-gradient(circle, rgba(11,107,93,0.14) 0%, rgba(11,107,93,0.04) 45%, rgba(11,107,93,0) 70%)",
      }}
    />
    <div
      style={{
        position: "absolute",
        width: 820,
        height: 820,
        left: -320,
        bottom: -420,
        borderRadius: "50%",
        background:
          "radial-gradient(circle, rgba(180,83,9,0.09) 0%, rgba(180,83,9,0.02) 48%, rgba(180,83,9,0) 72%)",
      }}
    />
    <div
      style={{
        position: "absolute",
        inset: 0,
        opacity: 0.5,
        backgroundImage:
          "linear-gradient(to right, rgba(22,33,30,0.045) 1px, transparent 1px), linear-gradient(to bottom, rgba(22,33,30,0.045) 1px, transparent 1px)",
        backgroundSize: "96px 96px",
      }}
    />
  </AbsoluteFill>
);

const SCENE_STARTS = [0, 96, 232, 340, 486, 602, 714, 830, 952];

export const Chrome: React.FC = () => {
  const frame = useCurrentFrame();
  const { durationInFrames } = useVideoConfig();
  const active = Math.max(
    0,
    SCENE_STARTS.filter((start) => frame >= start).length - 1,
  );
  const progress = Math.min(1, frame / (durationInFrames - 1));

  return (
    <AbsoluteFill style={{ pointerEvents: "none" }}>
      <div
        style={{
          position: "absolute",
          left: 140,
          right: 140,
          bottom: 52,
          display: "flex",
          justifyContent: "space-between",
          alignItems: "flex-end",
          fontFamily,
          fontSize: 20,
          letterSpacing: 2.5,
          color: colors.mist,
        }}
      >
        <span>卡阅 · 离线只读</span>
        <span style={{ fontFamily: numberFamily, letterSpacing: 3 }}>
          {String(active + 1).padStart(2, "0")} / 09
        </span>
      </div>
      <div
        style={{
          position: "absolute",
          left: 140,
          right: 140,
          bottom: 40,
          height: 2,
          background: colors.hairline,
        }}
      >
        <div
          style={{
            width: `${progress * 100}%`,
            height: "100%",
            background: colors.pine,
          }}
        />
      </div>
    </AbsoluteFill>
  );
};

export const SceneWrap: React.FC<{
  duration: number;
  holdIn?: number;
  outFrames?: number;
  children: ReactNode;
  style?: CSSProperties;
}> = ({ duration, holdIn = 10, outFrames = 12, children, style }) => {
  const frame = useCurrentFrame();
  return (
    <AbsoluteFill
      style={{
        opacity: sceneOpacity(frame, duration, 12, outFrames, holdIn),
        fontFamily,
        ...style,
      }}
    >
      {children}
    </AbsoluteFill>
  );
};

export const Eyebrow: React.FC<{
  children: ReactNode;
  tone?: "pine" | "amber" | "blue";
  style?: CSSProperties;
}> = ({ children, tone = "pine", style }) => {
  const color =
    tone === "amber" ? colors.amber : tone === "blue" ? colors.blue : colors.pine;
  return (
    <div
      style={{
        display: "flex",
        alignItems: "center",
        gap: 16,
        fontSize: 22,
        fontWeight: 700,
        letterSpacing: 4,
        color,
        ...style,
      }}
    >
      <span style={{ width: 30, height: 2, background: color, display: "block" }} />
      {children}
    </div>
  );
};

export const Headline: React.FC<{
  children: ReactNode;
  size?: number;
  style?: CSSProperties;
}> = ({ children, size = 82, style }) => (
  <div
    style={{
      fontSize: size,
      lineHeight: 1.14,
      fontWeight: 700,
      letterSpacing: -2,
      color: colors.ink,
      ...style,
    }}
  >
    {children}
  </div>
);

export const Body: React.FC<{
  children: ReactNode;
  size?: number;
  style?: CSSProperties;
}> = ({ children, size = 32, style }) => (
  <div
    style={{
      fontSize: size,
      lineHeight: 1.6,
      color: colors.secondary,
      fontWeight: 400,
      ...style,
    }}
  >
    {children}
  </div>
);

export const Pill: React.FC<{
  children: ReactNode;
  tone?: "pine" | "amber" | "blue" | "plain";
  style?: CSSProperties;
}> = ({ children, tone = "pine", style }) => {
  const palette = {
    pine: { fg: colors.pineDeep, bg: colors.pineSoft },
    amber: { fg: colors.amber, bg: colors.amberSoft },
    blue: { fg: colors.blue, bg: colors.blueSoft },
    plain: { fg: colors.secondary, bg: "#EDF1EE" },
  }[tone];
  return (
    <div
      style={{
        display: "inline-flex",
        alignItems: "center",
        borderRadius: 999,
        padding: "11px 22px",
        fontSize: 22,
        fontWeight: 700,
        letterSpacing: 0.5,
        color: palette.fg,
        background: palette.bg,
        whiteSpace: "nowrap",
        ...style,
      }}
    >
      {children}
    </div>
  );
};

export const AppMark: React.FC<{ size?: number; style?: CSSProperties }> = ({
  size = 132,
  style,
}) => (
  <div
    style={{
      width: size,
      height: size,
      borderRadius: size * 0.235,
      overflow: "hidden",
      boxShadow: "0 24px 50px rgba(6,72,63,0.24)",
      ...style,
    }}
  >
    <svg viewBox="0 0 108 108" width="100%" height="100%">
      <defs>
        <linearGradient id="markBg" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#074139" />
          <stop offset="1" stopColor="#0E7A69" />
        </linearGradient>
      </defs>
      <rect width="108" height="108" fill="url(#markBg)" />
      <g transform="rotate(-12 56 48)">
        <rect x="31" y="29" width="49" height="33" rx="6" fill="#2E9C88" />
      </g>
      <g transform="rotate(-2 54 56)">
        <rect x="28" y="38" width="53" height="34" rx="6" fill="#1C7F6E" />
      </g>
      <g transform="rotate(5 54 63)">
        <rect x="26" y="46" width="52" height="34" rx="6" fill="#F7F2E7" />
        <rect x="26" y="46" width="52" height="8" rx="4" fill="#0B6B5D" />
        <rect x="33" y="60" width="13" height="8" rx="2" fill="#D7A648" />
        <rect x="33" y="72" width="30" height="2.6" rx="1.3" fill="#BFD8CF" />
        <rect x="33" y="76" width="22" height="2.6" rx="1.3" fill="#BFD8CF" />
      </g>
      <g fill="none" stroke="#7FD3C0" strokeWidth="3" strokeLinecap="round">
        <path d="M84 54 A8 8 0 0 1 84 70" />
        <path d="M89 49 A14 14 0 0 1 89 75" />
        <path d="M94 44 A20 20 0 0 1 94 80" />
      </g>
    </svg>
  </div>
);

export const NfcRings: React.FC<{
  size?: number;
  style?: CSSProperties;
  opacity?: number;
}> = ({ size = 860, style, opacity = 1 }) => {
  const frame = useCurrentFrame();
  return (
    <div
      style={{
        position: "absolute",
        width: size,
        height: size,
        pointerEvents: "none",
        opacity,
        ...style,
      }}
    >
      {[0, 1, 2].map((index) => {
        const phase = ((frame * 0.55 + index * 34) % 102) / 102;
        const scale = 0.62 + phase * 0.52;
        const ringOpacity = interpolate(
          phase,
          [0, 0.12, 1],
          [0, 0.22, 0],
          clamp,
        );
        return (
          <div
            key={index}
            style={{
              position: "absolute",
              inset: 0,
              borderRadius: "50%",
              border: `2px solid ${colors.pine}`,
              opacity: ringOpacity,
              scale,
            }}
          />
        );
      })}
      <div
        style={{
          position: "absolute",
          inset: size * 0.18,
          borderRadius: "50%",
          border: `2px solid rgba(11,107,93,0.16)`,
        }}
      />
    </div>
  );
};

export const LiveBadge: React.FC<{ label?: string; style?: CSSProperties }> = ({
  label = "APP 实际操作",
  style,
}) => {
  const frame = useCurrentFrame();
  const pulse = 0.45 + 0.55 * (0.5 + 0.5 * Math.sin((frame / 16) * Math.PI));

  return (
    <div
      style={{
        position: "absolute",
        left: "50%",
        bottom: -20,
        translate: "-50% 0px",
        display: "inline-flex",
        alignItems: "center",
        gap: 9,
        padding: "8px 16px",
        borderRadius: 999,
        background: colors.paper,
        border: `1px solid ${colors.hairline}`,
        boxShadow: "0 10px 24px rgba(22,33,30,0.10)",
        fontFamily: monoFamily,
        fontSize: 15,
        letterSpacing: 1.4,
        color: colors.pineDeep,
        whiteSpace: "nowrap",
        ...style,
      }}
    >
      <span
        style={{
          width: 8,
          height: 8,
          borderRadius: "50%",
          background: colors.pine,
          opacity: pulse,
        }}
      />
      {label}
    </div>
  );
};

export const Phone: React.FC<{
  src?: string;
  video?: string;
  startFrom?: number;
  playbackRate?: number;
  width?: number;
  style?: CSSProperties;
  children?: ReactNode;
}> = ({ src, video, startFrom = 0, playbackRate = 1, width = 400, style, children }) => {
  const bezel = Math.round(width * 0.028);
  const height = Math.round(((width - bezel * 2) * 1048) / 720);
  return (
    <div style={{ position: "absolute", width, ...style }}>
      <div
        style={{
          borderRadius: width * 0.13,
          background: colors.black,
          padding: bezel,
          boxShadow:
            "0 60px 110px rgba(6,72,63,0.22), 0 16px 34px rgba(6,72,63,0.12)",
        }}
      >
        <div
          style={{
            position: "relative",
            height,
            borderRadius: width * 0.105,
            overflow: "hidden",
            background: "#FFFFFF",
          }}
        >
          {video ? (
            <OffthreadVideo
              src={staticFile(video)}
              startFrom={startFrom}
              playbackRate={playbackRate}
              muted
              style={{
                width: "100%",
                height: "100%",
                objectFit: "cover",
                display: "block",
              }}
            />
          ) : (
            <Img
              src={staticFile(src!)}
              style={{
                width: "100%",
                height: "100%",
                objectFit: "cover",
                display: "block",
              }}
            />
          )}
          <div
            style={{
              position: "absolute",
              left: 0,
              right: 0,
              bottom: 0,
              height: Math.round(height * 0.07),
              background:
                "linear-gradient(to bottom, rgba(255,255,255,0) 0%, rgba(255,255,255,0.9) 76%, #FFFFFF 100%)",
            }}
          />
        </div>
      </div>
      {children}
    </div>
  );
};

export const FloatCard: React.FC<{
  children: ReactNode;
  style?: CSSProperties;
}> = ({ children, style }) => (
  <div
    style={{
      position: "absolute",
      background: colors.paper,
      border: `1px solid ${colors.hairline}`,
      borderRadius: 18,
      padding: "16px 22px",
      boxShadow: "0 18px 38px rgba(22,33,30,0.13)",
      fontFamily,
      fontSize: 23,
      fontWeight: 600,
      color: colors.ink,
      whiteSpace: "nowrap",
      ...style,
    }}
  >
    {children}
  </div>
);

export const FeatureRow: React.FC<{
  index: string;
  title: string;
  detail?: string;
  style?: CSSProperties;
}> = ({ index, title, detail, style }) => (
  <div
    style={{
      display: "flex",
      alignItems: "flex-start",
      gap: 22,
      padding: "18px 0",
      borderBottom: `1px solid ${colors.hairline}`,
      ...style,
    }}
  >
    <div
      style={{
        width: 42,
        height: 42,
        borderRadius: 12,
        background: colors.pineSoft,
        color: colors.pine,
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        fontFamily: numberFamily,
        fontSize: 20,
        fontWeight: 700,
        flexShrink: 0,
      }}
    >
      {index}
    </div>
    <div>
      <div style={{ fontSize: 30, fontWeight: 700, color: colors.ink }}>
        {title}
      </div>
      {detail ? (
        <div style={{ marginTop: 6, fontSize: 23, color: colors.mist }}>
          {detail}
        </div>
      ) : null}
    </div>
  </div>
);

export const Stat: React.FC<{
  value: string;
  label: string;
  suffix?: string;
  style?: CSSProperties;
}> = ({ value, label, suffix, style }) => (
  <div style={style}>
    <div
      style={{
        display: "flex",
        alignItems: "baseline",
        gap: 12,
        color: colors.pine,
      }}
    >
      <span
        style={{
          fontFamily: numberFamily,
          fontSize: 76,
          fontWeight: 700,
          letterSpacing: -1,
          lineHeight: 1,
        }}
      >
        {value}
      </span>
      {suffix ? (
        <span style={{ fontSize: 24, color: colors.secondary, fontWeight: 600 }}>
          {suffix}
        </span>
      ) : null}
    </div>
    <div style={{ marginTop: 10, fontSize: 24, color: colors.mist }}>{label}</div>
  </div>
);

export const MaskedNumber: React.FC<{ style?: CSSProperties }> = ({ style }) => (
  <div
    style={{
      display: "inline-flex",
      alignItems: "center",
      gap: 22,
      padding: "20px 30px",
      borderRadius: 22,
      background: colors.paper,
      border: `1px solid ${colors.hairline}`,
      boxShadow: "0 20px 44px rgba(22,33,30,0.08)",
      ...style,
    }}
  >
    <span
      style={{
        fontFamily: monoFamily,
        fontSize: 46,
        letterSpacing: 3,
        color: colors.ink,
      }}
    >
      476173 **** 7890
    </span>
    <span
      style={{
        borderRadius: 999,
        background: colors.pineSoft,
        color: colors.pineDeep,
        fontSize: 18,
        fontWeight: 700,
        padding: "7px 14px",
        letterSpacing: 1,
      }}
    >
      已脱敏
    </span>
  </div>
);
