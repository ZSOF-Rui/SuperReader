import React from "react";
import {
  interpolate,
  spring,
  useCurrentFrame,
  useVideoConfig,
} from "remotion";
import {
  AppMark,
  Body,
  NfcRings,
  Pill,
  SceneWrap,
} from "../components";
import { colors, numberFamily } from "../theme";
import { clamp, riseStyle } from "../anim";

export const Closing: React.FC<{ duration: number }> = ({ duration }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const markSpring = spring({
    frame: Math.max(0, frame - 3),
    fps,
    config: { damping: 18, mass: 0.8, stiffness: 100 },
  });
  const rule = interpolate(frame, [24, 52], [0, 280], {
    ...clamp,
    easing: (t) => 1 - Math.pow(1 - t, 4),
  });

  return (
    <SceneWrap duration={duration} outFrames={0} holdIn={4}>
      <div
        style={{
          position: "absolute",
          width: 1080,
          height: 1080,
          left: 420,
          top: -40,
          opacity: 0.8,
        }}
      >
        <NfcRings size={1080} opacity={0.8} />
      </div>

      <div
        style={{
          position: "absolute",
          left: 0,
          right: 0,
          top: 0,
          bottom: 0,
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          textAlign: "center",
        }}
      >
        <div
          style={{
            marginTop: 176,
            opacity: interpolate(frame, [0, 12], [0, 1], clamp),
            scale: markSpring,
          }}
        >
          <AppMark size={124} />
        </div>

        <div
          style={{
            marginTop: 30,
            fontSize: 96,
            fontWeight: 700,
            letterSpacing: 6,
            color: colors.ink,
            ...riseStyle(frame, 8, 28, 18),
          }}
        >
          卡阅
        </div>
        <div
          style={{
            marginTop: 14,
            width: rule,
            height: 5,
            borderRadius: 3,
            background: colors.pine,
          }}
        />

        <div
          style={{
            marginTop: 24,
            display: "flex",
            alignItems: "center",
            gap: 14,
            ...riseStyle(frame, 16, 20, 16),
          }}
        >
          <Pill tone="plain">v1.3.0</Pill>
          <Pill tone="plain">Android 8.0+</Pill>
          <Pill>仅 NFC 权限</Pill>
        </div>

        <Body
          size={38}
          style={{
            marginTop: 34,
            color: colors.secondary,
            ...riseStyle(frame, 22, 22, 16),
          }}
        >
          交通卡、银行卡与电子证件，轻触即可读懂。
        </Body>

        <div
          style={{
            marginTop: 24,
            display: "flex",
            gap: 16,
            ...riseStyle(frame, 28, 18, 16),
          }}
        >
          <Pill tone="plain">离线</Pill>
          <Pill tone="plain">只读</Pill>
          <Pill tone="plain">不联网</Pill>
        </div>

        <div
          style={{
            marginTop: 16,
            fontSize: 21,
            color: colors.secondary,
            ...riseStyle(frame, 33, 14, 12),
          }}
        >
          读取结果可保存到本机，并自定义名称
        </div>

        <div
          style={{
            marginTop: 30,
            fontSize: 20,
            letterSpacing: 1,
            color: colors.mist,
            ...riseStyle(frame, 36, 14, 14),
          }}
        >
          全部解析在本机完成，应用不联网查询
        </div>
      </div>

      <div
        style={{
          position: "absolute",
          left: 0,
          right: 0,
          bottom: 150,
          textAlign: "center",
          fontFamily: numberFamily,
          fontSize: 18,
          letterSpacing: 6,
          color: colors.mist,
          opacity: interpolate(frame, [44, 62], [0, 1], clamp),
        }}
      >
        READ ONLY · OFFLINE · PRIVATE
      </div>
    </SceneWrap>
  );
};
