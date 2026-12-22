import { Easing, interpolate } from "remotion";

export const clamp = {
  extrapolateLeft: "clamp" as const,
  extrapolateRight: "clamp" as const,
};

export const enter = (frame: number, delay = 0, duration = 20) =>
  interpolate(frame, [delay, delay + duration], [0, 1], {
    ...clamp,
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });

export const sceneOpacity = (
  frame: number,
  duration: number,
  inFrames = 12,
  outFrames = 12,
  inDelay = 0,
) => {
  const fadeIn = interpolate(frame, [inDelay, inDelay + inFrames], [0, 1], clamp);
  const fadeOut =
    outFrames > 0
      ? interpolate(frame, [duration - outFrames, duration], [1, 0], clamp)
      : 1;
  return Math.min(fadeIn, fadeOut);
};

export const sceneLift = (frame: number, duration: number) =>
  interpolate(frame, [0, 14], [22, 0], {
    ...clamp,
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  }) +
  interpolate(frame, [duration - 14, duration], [0, -22], clamp);

export const riseStyle = (
  frame: number,
  delay = 0,
  distance = 28,
  duration = 20,
) => {
  const progress = enter(frame, delay, duration);
  return {
    opacity: progress,
    translate: `0px ${(1 - progress) * distance}px`,
  };
};

export const loopFloat = (frame: number, amplitude = 7, period = 86, phase = 0) =>
  Math.sin((frame / period) * Math.PI * 2 + phase) * amplitude;

export const countValue = (
  frame: number,
  delay: number,
  duration: number,
  target: number,
) => {
  const progress = enter(frame, delay, duration);
  return Math.round(target * progress).toLocaleString("en-US");
};
