import React from "react";
import { useCurrentFrame } from "remotion";
import {
  Body,
  Eyebrow,
  FloatCard,
  Headline,
  LiveBadge,
  Phone,
  SceneWrap,
} from "../components";
import { colors } from "../theme";
import { enter, riseStyle } from "../anim";

const has = ["卡号（默认脱敏）", "有效期", "应用标签", "国家 / 货币", "AIP / AFL", "电子现金余额"];
const logs = ["9F4D 日志入口", "9F4F 记录格式", "金额与时间", "交易类型与终端"];
export const Bank: React.FC<{ duration: number }> = ({ duration }) => {
  const frame = useCurrentFrame();
  const phoneIn = enter(frame, 5, 22);

  return (
    <SceneWrap duration={duration} holdIn={4} outFrames={8}>
      <div style={{ position: "absolute", left: 130, top: 138, width: 820 }}>
        <div style={riseStyle(frame, 2, 14, 14)}>
          <Eyebrow tone="amber">04 · 银行卡</Eyebrow>
        </div>
        <Headline size={74} style={{ marginTop: 18, ...riseStyle(frame, 4, 26, 18) }}>
          只读芯片，
          <br />
          不做推断
        </Headline>
        <Body
          size={26}
          style={{ marginTop: 14, maxWidth: 760, ...riseStyle(frame, 10, 20, 16) }}
        >
          银联 PBOC 与 EMV 支付应用按 AID 逐一枚举，卡号、有效期与应用信息均取自芯片原文。
        </Body>

        <div
          style={{
            marginTop: 22,
            padding: "18px 24px",
            borderRadius: 20,
            background: colors.pineSoft,
            border: "1px solid rgba(11,107,93,0.14)",
            ...riseStyle(frame, 16, 18, 16),
          }}
        >
          <div
            style={{
              fontSize: 20,
              fontWeight: 700,
              letterSpacing: 2,
              color: colors.pineDeep,
            }}
          >
            芯片内数据
          </div>
          <div
            style={{
              marginTop: 10,
              display: "flex",
              flexWrap: "wrap",
              gap: "8px 18px",
              fontSize: 21,
              color: colors.pineDeep,
            }}
          >
            {has.map((item, i) => (
              <span
                key={item}
                style={{
                  opacity: riseStyle(frame, 20 + i * 2, 8, 10).opacity,
                  translate: riseStyle(frame, 20 + i * 2, 8, 10).translate,
                }}
              >
                · {item}
              </span>
            ))}
          </div>
        </div>

        <div
          style={{
            marginTop: 12,
            padding: "18px 24px",
            borderRadius: 20,
            background: colors.blueSoft,
            border: "1px solid rgba(29,78,216,0.16)",
            ...riseStyle(frame, 26, 18, 16),
          }}
        >
          <div
            style={{
              fontSize: 20,
              fontWeight: 700,
              letterSpacing: 2,
              color: colors.blue,
            }}
          >
            交易日志
          </div>
          <div
            style={{
              marginTop: 10,
              display: "flex",
              flexWrap: "wrap",
              gap: "8px 18px",
              fontSize: 21,
              color: "#1E3A8A",
            }}
          >
            {logs.map((item, i) => (
              <span
                key={item}
                style={{
                  opacity: riseStyle(frame, 32 + i * 2, 8, 10).opacity,
                  translate: riseStyle(frame, 32 + i * 2, 8, 10).translate,
                }}
              >
                · {item}
              </span>
            ))}
          </div>
        </div>

        <div
          style={{
            marginTop: 16,
            fontSize: 20,
            color: colors.mist,
            ...riseStyle(frame, 42, 14, 14),
          }}
        >
          交易记录按芯片内日志逐条解析；
          <br />
          全部在本机完成，应用不联网。
        </div>
      </div>

      <Phone
        video="demo-visa.mp4"
        playbackRate={0.82}
        width={432}
        style={{
          right: 180,
          top: 104,
          opacity: phoneIn,
          translate: `0px ${(1 - phoneIn) * 48}px`,
        }}
      >
        <FloatCard
          style={{
            right: "calc(100% + 18px)",
            top: 506,
            borderColor: "rgba(180,83,9,0.18)",
            ...riseStyle(frame, 30, 14, 16),
          }}
        >
          <span style={{ color: colors.amber, marginRight: 10 }}>$</span>
          USD 电子现金 12.50
        </FloatCard>
        <LiveBadge label="APP 实际操作 · Visa 信用卡" />
      </Phone>
    </SceneWrap>
  );
};
