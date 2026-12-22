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
  ["01", "发卡城市与省份", "交通联合发卡机构、城市代码本地还原"],
  ["02", "应用有效期与卡种", "应用生效、失效日期，EP / EC 双应用"],
  ["03", "电子钱包余额", "按标准读取芯片内的电子现金余额"],
  ["04", "消费、充值与行程", "视卡内公开文件与权限而定"],
];

export const Transit: React.FC<{ duration: number }> = ({ duration }) => {
  const frame = useCurrentFrame();
  const phoneIn = enter(frame, 5, 22);
  const halo = enter(frame, 2, 26);

  return (
    <SceneWrap duration={duration} holdIn={4} outFrames={8}>
      <div style={{ position: "absolute", left: 130, top: 138, width: 880 }}>
        <div style={riseStyle(frame, 2, 14, 14)}>
          <Eyebrow>02 · 交通卡</Eyebrow>
        </div>
        <Headline size={74} style={{ marginTop: 18, ...riseStyle(frame, 4, 26, 18) }}>
          一张交通卡，
          <br />
          四项关键信息
        </Headline>
        <Body
          size={27}
          style={{ marginTop: 16, maxWidth: 780, ...riseStyle(frame, 10, 20, 16) }}
        >
          交通联合与城市一卡通，按标准读取芯片公开文件。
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

      <div
        style={{
          position: "absolute",
          width: 660,
          height: 660,
          right: 62,
          top: 62,
          borderRadius: "50%",
          background:
            "radial-gradient(circle, rgba(11,107,93,0.16) 0%, rgba(11,107,93,0.03) 60%, rgba(11,107,93,0) 72%)",
          opacity: halo,
        }}
      />

      <Phone
        video="demo-transit.mp4"
        width={440}
        style={{
          right: 190,
          top: 112,
          opacity: phoneIn,
          translate: `0px ${(1 - phoneIn) * 48}px`,
        }}
      >
        <FloatCard
          style={{
            right: "calc(100% + 18px)",
            top: 352,
            borderColor: colors.pineSoft,
            ...riseStyle(frame, 30, 14, 16),
          }}
        >
          <span style={{ color: colors.pine, marginRight: 10 }}>✓</span>
          有效期 2034.12.31
        </FloatCard>
        <FloatCard
          style={{
            right: "calc(100% + 18px)",
            top: 466,
            ...riseStyle(frame, 38, 14, 16),
          }}
        >
          <span style={{ color: colors.amber, marginRight: 10 }}>¥</span>
          电子钱包 47.60
        </FloatCard>
        <LiveBadge label="APP 实际操作 · 黄山交通联合卡" />
      </Phone>
    </SceneWrap>
  );
};
