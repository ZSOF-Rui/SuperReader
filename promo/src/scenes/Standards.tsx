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

const standards = [
  ["JT/T 978", "交通联合", "城市公共交通 IC 卡技术规范"],
  ["GB/T 31778-2015", "城市一卡通", "数字城市一卡通互联互通"],
  ["JR/T 0025", "银联 PBOC", "中国金融集成电路（IC）卡规范"],
  ["EMV Book 1–4", "EMV 银行卡", "Visa · Mastercard · Amex · JCB"],
  ["ICAO 9303", "电子证件", "电子护照与卡式通行证机读区"],
];

const terminalLines = [
  { kind: "cmd", text: "00 A4 04 00 07 A0 00 00 00 03 10 10" },
  { kind: "res", text: "6F 1A 84 07 A0 00 00 00 03 10 10 90 00" },
  { kind: "cmd", text: "80 5C 00 02 04" },
  { kind: "res", text: "9F 79 01 32 90 00" },
  { kind: "cmd", text: "00 B0 00 00 00 2A" },
  { kind: "res", text: "70 28 57 13 62 00 00 00 00 00 00 90 00" },
];

const totalChars = terminalLines.reduce((sum, line) => sum + line.text.length, 0);

export const Standards: React.FC<{ duration: number }> = ({ duration }) => {
  const frame = useCurrentFrame();
  const revealed = Math.floor(
    interpolate(frame, [6, 82], [0, totalChars], clamp),
  );
  const active = Math.min(4, Math.max(0, Math.floor((frame - 10) / 13)));
  const cursorOn = Math.floor(frame / 8) % 2 === 0;
  const scanY = ((frame * 2.4) % 620) + 60;

  let consumed = 0;

  return (
    <SceneWrap duration={duration} holdIn={4} outFrames={8}>
      <div style={{ position: "absolute", left: 140, top: 132, width: 880 }}>
        <div style={riseStyle(frame, 2, 14, 14)}>
          <Eyebrow tone="blue">08 · 标准</Eyebrow>
        </div>
        <Headline size={80} style={{ marginTop: 16, ...riseStyle(frame, 4, 26, 18) }}>
          依据公开标准，
          <br />
          逐项解析
        </Headline>
        <Body
          size={26}
          style={{ marginTop: 14, maxWidth: 740, ...riseStyle(frame, 10, 20, 16) }}
        >
          每个字段都能追溯到公开标准与原始 APDU。
        </Body>

        <div style={{ marginTop: 22 }}>
          {standards.map(([code, name, note], index) => (
            <div
              key={code}
              style={{
                display: "flex",
                alignItems: "center",
                height: 74,
                position: "relative",
                background:
                  index === active ? "rgba(11,107,93,0.055)" : "transparent",
                borderRadius: 10,
                ...riseStyle(frame, 14 + index * 4, 18, 14),
              }}
            >
              <div
                style={{
                  position: "absolute",
                  left: 0,
                  top: 12,
                  bottom: 12,
                  width: 4,
                  borderRadius: 2,
                  background: colors.pine,
                  opacity: index === active ? 1 : 0,
                }}
              />
              <div
                style={{
                  width: 300,
                  paddingLeft: 18,
                  fontFamily: monoFamily,
                  fontSize: 22,
                  fontWeight: 700,
                  color: colors.pine,
                  letterSpacing: -0.3,
                }}
              >
                {code}
              </div>
              <div style={{ width: 200, fontSize: 26, fontWeight: 700, color: colors.ink }}>
                {name}
              </div>
              <div style={{ flex: 1, fontSize: 21, color: colors.mist }}>{note}</div>
            </div>
          ))}
        </div>

        <div
          style={{
            marginTop: 16,
            fontFamily: monoFamily,
            fontSize: 18,
            color: colors.mist,
            letterSpacing: 0.5,
            ...riseStyle(frame, 34, 14, 14),
          }}
        >
          ISO/IEC 14443 · ISO/IEC 7816-4 · ICAO Doc 9303
        </div>
      </div>

      <div
        style={{
          position: "absolute",
          left: 1052,
          top: 128,
          width: 728,
          height: 612,
          borderRadius: 24,
          background: colors.paper,
          border: `1px solid ${colors.hairline}`,
          boxShadow: "0 40px 90px rgba(6,72,63,0.14)",
          overflow: "hidden",
          ...riseStyle(frame, 6, 30, 20),
        }}
      >
        <div
          style={{
            height: 58,
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            padding: "0 24px",
            background: "#EDF1EE",
            borderBottom: `1px solid ${colors.hairline}`,
          }}
        >
          <div style={{ display: "flex", alignItems: "center", gap: 9 }}>
            {[0, 1, 2].map((i) => (
              <span
                key={i}
                style={{
                  width: 10,
                  height: 10,
                  borderRadius: "50%",
                  background: i === 0 ? colors.pine : colors.hairline,
                }}
              />
            ))}
          </div>
          <div
            style={{
              fontFamily: monoFamily,
              fontSize: 15,
              letterSpacing: 2,
              color: colors.mist,
            }}
          >
            APDU · ISO 7816-4
          </div>
          <div
            style={{
              fontFamily: monoFamily,
              fontSize: 14,
              letterSpacing: 1,
              color: colors.pine,
              border: `1px solid rgba(11,107,93,0.24)`,
              borderRadius: 999,
              padding: "4px 12px",
            }}
          >
            READ ONLY
          </div>
        </div>

        <div style={{ position: "relative", padding: "24px 26px" }}>
          <div
            style={{
              position: "absolute",
              left: 0,
              right: 0,
              top: scanY,
              height: 2,
              background:
                "linear-gradient(90deg, rgba(11,107,93,0) 0%, rgba(11,107,93,0.25) 50%, rgba(11,107,93,0) 100%)",
            }}
          />
          {terminalLines.map((line, index) => {
            const start = consumed;
            consumed += line.text.length;
            const visible = Math.max(0, Math.min(line.text.length, revealed - start));
            if (visible <= 0) {
              return null;
            }
            const shown = line.text.slice(0, visible);
            const isCmd = line.kind === "cmd";
            const isLast = revealed < start + line.text.length;
            return (
              <div
                key={index}
                style={{
                  display: "flex",
                  gap: 12,
                  fontFamily: monoFamily,
                  fontSize: 20,
                  lineHeight: 1.9,
                  color: colors.ink,
                  whiteSpace: "pre",
                }}
              >
                <span style={{ color: isCmd ? colors.pine : colors.mist }}>
                  {isCmd ? ">" : "<"}
                </span>
                <span>
                  {shown}
                  {isLast && cursorOn ? (
                    <span style={{ color: colors.pine, fontWeight: 700 }}>▍</span>
                  ) : null}
                </span>
              </div>
            );
          })}
          {revealed >= totalChars ? (
            <div
              style={{
                marginTop: 18,
                display: "inline-flex",
                alignItems: "center",
                gap: 10,
                fontFamily: monoFamily,
                fontSize: 18,
                color: colors.pineDeep,
                background: colors.pineSoft,
                borderRadius: 999,
                padding: "7px 16px",
              }}
            >
              <span
                style={{
                  width: 8,
                  height: 8,
                  borderRadius: "50%",
                  background: colors.pine,
                  opacity: cursorOn ? 1 : 0.35,
                }}
              />
              9000 · SELECT OK
            </div>
          ) : null}

          {revealed >= totalChars ? (
            <div
              style={{
                marginTop: 24,
                paddingTop: 16,
                borderTop: `1px solid ${colors.hairline}`,
                display: "grid",
                gridTemplateColumns: "1.4fr 1fr 1fr",
                gap: 18,
              }}
            >
              {[
                ["卡号", "476173 **** 7890"],
                ["有效期", "2030-12-31"],
                ["电子现金", "¥100.00"],
              ].map(([label, value]) => (
                <div key={label}>
                  <div
                    style={{
                      fontFamily: monoFamily,
                      fontSize: 14,
                      letterSpacing: 2,
                      color: colors.mist,
                    }}
                  >
                    {label}
                  </div>
                  <div
                    style={{
                      marginTop: 6,
                      fontFamily: monoFamily,
                      fontSize: 19,
                      color: colors.ink,
                    }}
                  >
                    {value}
                  </div>
                </div>
              ))}
            </div>
          ) : null}
        </div>
      </div>

      <div
        style={{
          position: "absolute",
          right: 144,
          top: 764,
          fontFamily: monoFamily,
          fontSize: 17,
          letterSpacing: 1,
          color: colors.mist,
          ...riseStyle(frame, 30, 14, 14),
        }}
      >
        原始文件与 APDU 全程可查
      </div>
    </SceneWrap>
  );
};
