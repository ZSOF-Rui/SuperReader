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
  ["01", "两个支付应用", "PPSE 未列出时主动探测，完整呈现 Visa 与银联应用"],
  ["02", "默认外币应用", "默认展示 Visa 应用，卡号、有效期与余额独立"],
  ["03", "一键切换 PBOC", "切换至银联应用，查看另一套芯片数据"],
];

export const Dual: React.FC<{ duration: number }> = ({ duration }) => {
  const frame = useCurrentFrame();
  const phoneIn = enter(frame, 5, 22);

  return (
    <SceneWrap duration={duration} holdIn={4} outFrames={8}>
      <div style={{ position: "absolute", left: 130, top: 148, width: 860 }}>
        <div style={riseStyle(frame, 2, 14, 14)}>
          <Eyebrow tone="amber">05 · 双标卡</Eyebrow>
        </div>
        <Headline size={76} style={{ marginTop: 18, ...riseStyle(frame, 4, 26, 18) }}>
          一张卡，
          <br />
          两套应用
        </Headline>
        <Body
          size={27}
          style={{ marginTop: 16, maxWidth: 780, ...riseStyle(frame, 10, 20, 16) }}
        >
          Visa 与银联双标卡，芯片内通常包含两个支付应用。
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
        video="demo-dual.mp4"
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
            top: 500,
            borderColor: "rgba(180,83,9,0.18)",
            ...riseStyle(frame, 34, 14, 16),
          }}
        >
          <span style={{ color: colors.amber, marginRight: 10 }}>⇄</span>
          默认外币 · 可切 PBOC
        </FloatCard>
        <LiveBadge label="APP 实际操作 · 双标 Visa 卡" />
      </Phone>
    </SceneWrap>
  );
};
