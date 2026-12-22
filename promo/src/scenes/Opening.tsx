import React from "react";
import { interpolate, useCurrentFrame } from "remotion";
import {
  Body,
  Eyebrow,
  FloatCard,
  Headline,
  LiveBadge,
  NfcRings,
  Phone,
  Pill,
  SceneWrap,
} from "../components";
import { colors, numberFamily } from "../theme";
import { clamp, riseStyle } from "../anim";

export const Opening: React.FC<{ duration: number }> = ({ duration }) => {
  const frame = useCurrentFrame();
  const phoneIn = interpolate(frame, [4, 26], [0, 1], {
    ...clamp,
    easing: (t) => 1 - Math.pow(1 - t, 3),
  });
  const ruleWidth = interpolate(frame, [16, 44], [0, 330], {
    ...clamp,
    easing: (t) => 1 - Math.pow(1 - t, 4),
  });

  return (
    <SceneWrap duration={duration} holdIn={0} outFrames={8}>
      <div style={{ position: "absolute", left: 140, top: 148, width: 980 }}>
        <div style={riseStyle(frame, 2, 14, 14)}>
          <Eyebrow>ANDROID · NFC · 离线读取</Eyebrow>
        </div>
        <Headline
          size={156}
          style={{
            marginTop: 22,
            letterSpacing: -6,
            lineHeight: 1.02,
            ...riseStyle(frame, 5, 34, 18),
          }}
        >
          卡阅
        </Headline>
        <div
          style={{
            marginTop: 18,
            width: ruleWidth,
            height: 5,
            borderRadius: 3,
            background: colors.pine,
          }}
        />
        <Body
          size={40}
          style={{
            marginTop: 26,
            color: colors.secondary,
            ...riseStyle(frame, 12, 26, 16),
          }}
        >
          轻触卡片，读取芯片中公开的余额、行程与证件信息。
        </Body>
        <div
          style={{
            marginTop: 40,
            display: "flex",
            flexWrap: "wrap",
            gap: 12,
            maxWidth: 980,
            ...riseStyle(frame, 20, 22, 16),
          }}
        >
          <Pill>交通联合</Pill>
          <Pill tone="blue">城市一卡通</Pill>
          <Pill tone="amber">银联 PBOC</Pill>
          <Pill tone="plain">Visa · Mastercard · Amex</Pill>
          <Pill tone="plain">电子护照 · 港澳台通行证</Pill>
        </div>
        <div
          style={{
            marginTop: 46,
            display: "flex",
            alignItems: "center",
            gap: 16,
            ...riseStyle(frame, 26, 16, 16),
          }}
        >
          <Pill tone="plain">v1.3.0</Pill>
          <span style={{ fontSize: 20, color: colors.mist, letterSpacing: 1 }}>
            双标卡双应用 · 电子证件 · 读取结果本机保存
          </span>
        </div>
      </div>

      <div
        style={{
          position: "absolute",
          width: 940,
          height: 940,
          right: -40,
          top: 30,
          opacity: 0.85,
        }}
      >
        <NfcRings size={940} opacity={0.85} />
      </div>

      <Phone
        video="demo-home.mp4"
        width={430}
        style={{
          right: 176,
          top: 128,
          opacity: phoneIn,
          translate: `0px ${(1 - phoneIn) * 44}px`,
        }}
      >
        <LiveBadge label="APP 实际操作 · 首页" />
      </Phone>

      <FloatCard
        style={{
          right: 640,
          bottom: 178,
          borderColor: colors.pineSoft,
          ...riseStyle(frame, 32, 16, 16),
        }}
      >
        <span style={{ color: colors.pine, marginRight: 10 }}>✓</span>
        余额、城市、线路、有效期
      </FloatCard>

      <div
        style={{
          position: "absolute",
          right: 214,
          bottom: 148,
          color: colors.mist,
          fontSize: 19,
          letterSpacing: 4,
          fontFamily: numberFamily,
          opacity: interpolate(frame, [30, 48], [0, 1], clamp),
        }}
      >
        READ ONLY · OFFLINE
      </div>
    </SceneWrap>
  );
};
