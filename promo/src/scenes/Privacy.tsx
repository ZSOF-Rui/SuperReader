import React from "react";
import { interpolate, useCurrentFrame } from "remotion";
import {
  Body,
  Eyebrow,
  Headline,
  SceneWrap,
} from "../components";
import { colors, monoFamily } from "../theme";
import { clamp, riseStyle } from "../anim";

const cards = [
  {
    index: "01",
    title: "只读",
    text: "只发送标准查询指令；不写卡、不擦除、不克隆。",
    tag: "READ ONLY",
  },
  {
    index: "02",
    title: "本地",
    text: "读取历史与手动保存的卡片只存在本机；安装包没有网络权限。",
    tag: "ON DEVICE",
  },
  {
    index: "03",
    title: "脱敏",
    text: "卡号默认打码，点一下才展开；手动保存时可保留完整数据。",
    tag: "MASKED",
  },
];

const LockIcon: React.FC<{ size?: number }> = ({ size = 22 }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
    <rect x="4.5" y="10" width="15" height="11" rx="3" stroke={colors.pine} strokeWidth="2" />
    <path d="M8 10V7.5a4 4 0 0 1 8 0V10" stroke={colors.pine} strokeWidth="2" strokeLinecap="round" />
    <circle cx="12" cy="15.5" r="1.6" fill={colors.pine} />
  </svg>
);

export const Privacy: React.FC<{ duration: number }> = ({ duration }) => {
  const frame = useCurrentFrame();
  const maskedCount = Math.floor(
    interpolate(frame, [34, 58], [0, 4], clamp),
  );
  const lockScale = interpolate(frame, [56, 66], [0.6, 1], clamp);
  const numberOpacity = interpolate(frame, [30, 40], [0, 1], clamp);

  return (
    <SceneWrap duration={duration} holdIn={4} outFrames={8}>
      <div style={{ position: "absolute", left: 140, top: 122 }}>
        <div style={riseStyle(frame, 2, 14, 14)}>
          <Eyebrow>07 · 只读设计</Eyebrow>
        </div>
        <Headline size={84} style={{ marginTop: 16, ...riseStyle(frame, 4, 26, 18) }}>
          不写卡，不克隆，不联网
        </Headline>
        <Body size={28} style={{ marginTop: 12, ...riseStyle(frame, 10, 20, 16) }}>
          这是一款读卡器，而不是复制器。
        </Body>
      </div>

      <div
        style={{
          position: "absolute",
          left: 140,
          right: 140,
          top: 404,
          display: "flex",
          gap: 26,
        }}
      >
        {cards.map((card, index) => {
          const bar = interpolate(frame, [14 + index * 5, 34 + index * 5], [0, 1], clamp);
          const shine = ((frame * 2.2 + index * 90) % 620) - 120;
          return (
            <div
              key={card.index}
              style={{
                flex: 1,
                height: 258,
                position: "relative",
                padding: "28px 30px",
                borderRadius: 24,
                background: colors.paper,
                border: `1px solid ${colors.hairline}`,
                boxShadow: "0 24px 50px rgba(22,33,30,0.07)",
                overflow: "hidden",
                ...riseStyle(frame, 13 + index * 5, 26, 16),
              }}
            >
              <div
                style={{
                  position: "absolute",
                  left: 0,
                  top: 0,
                  height: 4,
                  width: `${bar * 100}%`,
                  background: index === 1 ? colors.blue : colors.pine,
                }}
              />
              <div
                style={{
                  position: "absolute",
                  top: 0,
                  bottom: 0,
                  left: shine,
                  width: 80,
                  background:
                    "linear-gradient(90deg, rgba(255,255,255,0) 0%, rgba(11,107,93,0.05) 50%, rgba(255,255,255,0) 100%)",
                  rotate: "12deg",
                }}
              />
              <div
                style={{
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "space-between",
                }}
              >
                <span style={{ fontSize: 32, fontWeight: 700, color: colors.ink }}>
                  {card.title}
                </span>
                <span
                  style={{
                    fontSize: 19,
                    fontWeight: 700,
                    color: colors.pine,
                    background: colors.pineSoft,
                    borderRadius: 999,
                    padding: "6px 12px",
                  }}
                >
                  {card.index}
                </span>
              </div>
              <div
                style={{
                  marginTop: 18,
                  fontSize: 23,
                  lineHeight: 1.68,
                  color: colors.secondary,
                }}
              >
                {card.text}
              </div>
              <div
                style={{
                  position: "absolute",
                  left: 30,
                  bottom: 24,
                  fontFamily: monoFamily,
                  fontSize: 15,
                  letterSpacing: 3,
                  color: colors.mist,
                }}
              >
                {card.tag}
              </div>
            </div>
          );
        })}
      </div>

      <div
        style={{
          position: "absolute",
          left: 140,
          top: 716,
          display: "flex",
          alignItems: "center",
          gap: 24,
          opacity: numberOpacity,
        }}
      >
        <div style={{ fontSize: 21, color: colors.mist, width: 128, lineHeight: 1.5 }}>
          默认看到的
          <br />
          卡号
        </div>
        <div
          style={{
            display: "inline-flex",
            alignItems: "center",
            gap: 18,
            padding: "18px 28px",
            borderRadius: 20,
            background: colors.paper,
            border: `1px solid ${colors.hairline}`,
            boxShadow: "0 20px 44px rgba(22,33,30,0.08)",
          }}
        >
          <span
            style={{
              fontFamily: monoFamily,
              fontSize: 44,
              letterSpacing: 3,
              color: colors.ink,
            }}
          >
            {"476173 "}
            <span
              style={{
                display: "inline-block",
                minWidth: 128,
                color: maskedCount > 0 ? colors.ink : colors.pine,
                background:
                  maskedCount > 0 && maskedCount < 4
                    ? "rgba(11,107,93,0.10)"
                    : "transparent",
                borderRadius: 6,
              }}
            >
              {["0", "0", "1", "2"]
                .map((digit, i) => (i < maskedCount ? "*" : digit))
                .join("")}
            </span>
            {" 7890"}
          </span>
          <span
            style={{
              display: "inline-flex",
              alignItems: "center",
              gap: 7,
              borderRadius: 999,
              background: colors.pineSoft,
              color: colors.pineDeep,
              fontSize: 17,
              fontWeight: 700,
              padding: "7px 14px",
              letterSpacing: 1,
              scale: lockScale,
            }}
          >
            <LockIcon size={18} />
            已脱敏
          </span>
        </div>
      </div>

      <div
        style={{
          position: "absolute",
          right: 140,
          top: 760,
          fontSize: 20,
          color: colors.mist,
          textAlign: "right",
          ...riseStyle(frame, 44, 14, 14),
        }}
      >
        APK 仅申请 NFC 权限
        <br />
        无 INTERNET 权限
      </div>

      <div
        style={{
          position: "absolute",
          left: 140,
          right: 140,
          top: 872,
          paddingTop: 18,
          borderTop: `1px solid ${colors.hairline}`,
          display: "flex",
          justifyContent: "space-between",
          fontFamily: monoFamily,
          fontSize: 16,
          letterSpacing: 3,
          color: colors.mist,
          ...riseStyle(frame, 50, 10, 14),
        }}
      >
        <span>NO WRITE</span>
        <span>NO CLONE</span>
        <span>NO NETWORK</span>
      </div>
    </SceneWrap>
  );
};
