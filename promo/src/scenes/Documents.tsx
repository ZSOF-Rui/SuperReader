import React from "react";
import { useCurrentFrame } from "remotion";
import {
  Body,
  Eyebrow,
  FeatureRow,
  FloatCard,
  Headline,
  LiveBadge,
  Phone,
  SceneWrap,
} from "../components";
import { colors } from "../theme";
import { enter, riseStyle } from "../anim";

const features = [
  ["01", "三类电子证件", "普通电子护照、往来港澳通行证、往来台湾通行证"],
  ["02", "ICAO 9303 机读区", "证件号、出生日期与有效期用于生成 BAC 密钥"],
  ["03", "DG1 与 DG2", "读取姓名、号码与芯片证件照；指纹等扩展数据不读取"],
];

export const Documents: React.FC<{ duration: number }> = ({ duration }) => {
  const frame = useCurrentFrame();
  const phoneIn = enter(frame, 5, 22);

  return (
    <SceneWrap duration={duration} holdIn={4} outFrames={8}>
      <div style={{ position: "absolute", left: 130, top: 148, width: 860 }}>
        <div style={riseStyle(frame, 2, 14, 14)}>
          <Eyebrow tone="blue">06 · 电子证件</Eyebrow>
        </div>
        <Headline size={76} style={{ marginTop: 18, ...riseStyle(frame, 4, 26, 18) }}>
          护照与通行证，
          <br />
          同样可以读取
        </Headline>
        <Body
          size={27}
          style={{ marginTop: 16, maxWidth: 780, ...riseStyle(frame, 10, 20, 16) }}
        >
          按 ICAO Doc 9303 解析机读区，BAC 认证全程在本机完成。
        </Body>
        <div style={{ marginTop: 18 }}>
          {features.map(([index, title, detail], i) => (
            <div key={index} style={riseStyle(frame, 16 + i * 5, 18, 16)}>
              <FeatureRow
                index={index}
                title={title}
                detail={detail}
                style={{ width: 840, padding: "11px 0" }}
              />
            </div>
          ))}
        </div>
      </div>

      <Phone
        video="demo-doc.mp4"
        width={440}
        style={{
          right: 185,
          top: 112,
          opacity: phoneIn,
          translate: `0px ${(1 - phoneIn) * 46}px`,
        }}
      >
        <FloatCard
          style={{
            right: "calc(100% + 18px)",
            top: 388,
            borderColor: colors.blueSoft,
            ...riseStyle(frame, 30, 14, 16),
          }}
        >
          <span
            style={{
              display: "inline-flex",
              alignItems: "center",
              marginRight: 10,
              translate: "0px 2px",
            }}
          >
            <svg width="17" height="19" viewBox="0 0 17 19" fill="none">
              <rect
                x="2"
                y="8"
                width="13"
                height="9"
                rx="2.5"
                stroke={colors.blue}
                strokeWidth="1.8"
              />
              <path
                d="M5.2 8V5.8a3.3 3.3 0 0 1 6.6 0V8"
                stroke={colors.blue}
                strokeWidth="1.8"
                strokeLinecap="round"
              />
            </svg>
          </span>
          BAC 密钥仅存内存
        </FloatCard>
        <FloatCard
          style={{
            right: "calc(100% + 18px)",
            top: 500,
            ...riseStyle(frame, 38, 14, 16),
          }}
        >
          <span style={{ color: colors.pine, marginRight: 10 }}>✓</span>
          DG1 机读区 · DG2 证件照
        </FloatCard>
        <LiveBadge label="APP 实际操作 · 证件读取" />
      </Phone>
    </SceneWrap>
  );
};
