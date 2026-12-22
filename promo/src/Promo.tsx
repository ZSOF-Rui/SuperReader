import React from "react";
import { AbsoluteFill, Sequence } from "remotion";
import { Background, Chrome } from "./components";
import { Opening } from "./scenes/Opening";
import { Transit } from "./scenes/Transit";
import { Transactions } from "./scenes/Transactions";
import { Bank } from "./scenes/Bank";
import { Dual } from "./scenes/Dual";
import { Documents } from "./scenes/Documents";
import { Privacy } from "./scenes/Privacy";
import { Standards } from "./scenes/Standards";
import { Closing } from "./scenes/Closing";

export const Promo: React.FC = () => (
  <AbsoluteFill>
    <Background />
    <Sequence from={0} durationInFrames={100}>
      <Opening duration={100} />
    </Sequence>
    <Sequence from={96} durationInFrames={140}>
      <Transit duration={140} />
    </Sequence>
    <Sequence from={232} durationInFrames={112}>
      <Transactions duration={112} />
    </Sequence>
    <Sequence from={340} durationInFrames={150}>
      <Bank duration={150} />
    </Sequence>
    <Sequence from={486} durationInFrames={120}>
      <Dual duration={120} />
    </Sequence>
    <Sequence from={602} durationInFrames={116}>
      <Documents duration={116} />
    </Sequence>
    <Sequence from={714} durationInFrames={120}>
      <Privacy duration={120} />
    </Sequence>
    <Sequence from={830} durationInFrames={126}>
      <Standards duration={126} />
    </Sequence>
    <Sequence from={952} durationInFrames={194}>
      <Closing duration={194} />
    </Sequence>
    <Chrome />
  </AbsoluteFill>
);
