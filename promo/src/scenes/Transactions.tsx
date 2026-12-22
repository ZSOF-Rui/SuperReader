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
  Stat,
} from "../components";
import { colors } from "../theme";
import { countValue, enter, riseStyle } from "../anim";

export const Transactions: React.FC<{ duration: number }> = ({ duration }) => {
  const frame = useCurrentFrame();
  const phoneIn = enter(frame, 5, 22);

  return (
    <SceneWrap duration={duration} holdIn={4} outFrames={8}>
      <Phone
        video="demo-tx.mp4"
        width={420}
        style={{
          left: 148,
          top: 112,
          opacity: phoneIn,
          translate: `0px ${(1 - phoneIn) * 46}px`,
        }}
      >
        <LiveBadge label="APP 实际操作 · 交易页" />
      </Phone>

      <div
        style={{
          position: "absolute",
          left: 618,
          top: 352,
          display: "flex",
          alignItems: "center",
          gap: 0,
          ...riseStyle(frame, 26, 16, 16),
        }}
      >
        <div style={{ width: 40, height: 2, background: colors.pine }} />
        <FloatCard style={{ position: "relative", borderRadius: 16 }}>
          <span style={{ color: colors.amber, marginRight: 10 }}>公</span>
          屯溪老街 · 公交 1 路
        </FloatCard>
      </div>

      <div
        style={{
          position: "absolute",
          left: 618,
          top: 536,
          display: "flex",
          alignItems: "center",
          gap: 0,
          ...riseStyle(frame, 34, 16, 16),
        }}
      >
        <div style={{ width: 40, height: 2, background: colors.amber }} />
        <FloatCard style={{ position: "relative", borderRadius: 16, borderColor: colors.pineSoft }}>
          <span style={{ color: colors.pine, marginRight: 10 }}>＋</span>
          充值 ¥50.00
        </FloatCard>
      </div>

      <div style={{ position: "absolute", left: 930, top: 140, width: 860 }}>
        <div style={riseStyle(frame, 2, 14, 14)}>
          <Eyebrow tone="blue">03 · 交易记录</Eyebrow>
        </div>
        <Headline size={78} style={{ marginTop: 18, ...riseStyle(frame, 4, 26, 18) }}>
          每一笔交易，
          <br />
          都可追溯
        </Headline>
        <Body
          size={26}
          style={{ marginTop: 16, maxWidth: 760, ...riseStyle(frame, 10, 20, 16) }}
        >
          消费、充值、进站记录按时间倒序；城市、线路与站名由本地数据还原。
        </Body>

        <div
          style={{
            marginTop: 32,
            display: "flex",
            gap: 76,
            ...riseStyle(frame, 14, 20, 16),
          }}
        >
          <Stat
            value={countValue(frame, 12, 34, 26473)}
            suffix="个"
            label="公共交通站点已内置"
          />
          <Stat value={countValue(frame, 16, 34, 339)} suffix="座" label="交通联合城市" />
        </div>

        <div style={{ marginTop: 26, display: "flex", flexDirection: "column", gap: 12 }}>
          {[
            "消费 / 充值 / 进站记录",
            "本地与异地交易文件",
            "展开即可查看原始数据",
          ].map((item, index) => (
            <div
              key={item}
              style={{
                display: "flex",
                alignItems: "center",
                gap: 14,
                fontSize: 25,
                color: colors.secondary,
                ...riseStyle(frame, 22 + index * 5, 16, 14),
              }}
            >
              <span
                style={{
                  width: 9,
                  height: 9,
                  borderRadius: "50%",
                  background: colors.pine,
                  display: "block",
                }}
              />
              {item}
            </div>
          ))}
        </div>
      </div>
    </SceneWrap>
  );
};
