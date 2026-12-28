import React from "react";
import { Easing, Img, interpolate, spring, staticFile, useCurrentFrame, useVideoConfig } from "remotion";
import { C, fontFamily, gradient } from "../brand";

export const clamp = { extrapolateLeft: "clamp", extrapolateRight: "clamp" } as const;
export const outCubic = Easing.out(Easing.cubic);

/** Fade a scene in and out over its own duration. */
export const useFade = (duration: number, edge = 12) => {
  const frame = useCurrentFrame();
  return interpolate(frame, [0, edge, duration - edge, duration], [0, 1, 1, 0], clamp);
};

/** Words of [text] arrive one by one (slide up, blur to sharp). Words in [brackets] glow violet. */
export const Words = ({ text, size, delay = 0, weight = 900, color = C.snow, gap = 4, align = "left" }: {
  text: string; size: number; delay?: number; weight?: number; color?: string; gap?: number; align?: "left" | "center";
}) => {
  const frame = useCurrentFrame();
  return (
    <div style={{ fontFamily, fontSize: size, fontWeight: weight, lineHeight: 1.08, textAlign: align, letterSpacing: "-0.02em" }}>
      {text.split(" ").map((raw, index) => {
        const key = raw.startsWith("[");
        const word = raw.replace(/[[\]]/g, "");
        const p = interpolate(frame - delay - index * gap, [0, 14], [0, 1], { ...clamp, easing: outCubic });
        const style: React.CSSProperties = key
          ? { backgroundImage: "linear-gradient(90deg,#DCCBFF,#A98BFF)", WebkitBackgroundClip: "text", color: "transparent", filter: `blur(${(1 - p) * 10}px) drop-shadow(0 0 18px rgba(160,120,255,.7))` }
          : { color, filter: `blur(${(1 - p) * 10}px)` };
        return (
          <span key={index} style={{ display: "inline-block", marginRight: size * 0.26, opacity: p, transform: `translateY(${(1 - p) * 28}px)`, ...style }}>
            {word}
          </span>
        );
      })}
    </div>
  );
};

export const Kicker = ({ label, delay = 0 }: { label: string; delay?: number }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const s = spring({ frame: frame - delay, fps, config: { damping: 14, stiffness: 140 } });
  return (
    <div style={{ display: "inline-block", fontFamily, fontWeight: 800, fontSize: 28, letterSpacing: "0.3em", color: "white", padding: "12px 28px", borderRadius: 999, background: gradient, boxShadow: "0 8px 40px rgba(124,92,255,.5)", transform: `scale(${0.6 + 0.4 * s})`, opacity: Math.min(1, s * 1.4), transformOrigin: "left center" }}>
      {label}
    </div>
  );
};

/** Voice-over line as a subtitle, centred at the bottom. */
export const Subtitle = ({ text, delay = 8, duration }: { text: string; delay?: number; duration: number }) => {
  const frame = useCurrentFrame();
  const p = interpolate(frame, [delay, delay + 10, duration - 16, duration - 6], [0, 1, 1, 0], { ...clamp, easing: outCubic });
  return (
    <div style={{ position: "absolute", left: 120, right: 120, bottom: 62, textWrap: "balance" as never, textAlign: "center", fontFamily, fontWeight: 600, fontSize: 38, lineHeight: 1.25, color: C.snow, opacity: p, transform: `translateY(${(1 - p) * 14}px)`, textShadow: "0 2px 24px rgba(0,0,0,.8)" }}>
      {text}
    </div>
  );
};

/** A phone that rises in, floats gently, and slowly pushes in (camera move). */
export const Phone = ({ x, y, height, aspect, enter = 0, tilt = -6, children, push = 0.05, duration = 150 }: {
  x: number; y: number; height: number; aspect: number; enter?: number; tilt?: number; children: React.ReactNode; push?: number; duration?: number;
}) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const rise = spring({ frame: frame - enter, fps, config: { damping: 200 } });
  const width = height * aspect;
  const zoom = 1 + push * interpolate(frame, [0, duration], [0, 1], clamp);
  const bob = Math.sin(frame / 22) * 6;
  return (
    <div style={{ position: "absolute", left: x - width / 2, top: y - height / 2 + (1 - rise) * 240 + bob, width, height, opacity: rise, perspective: 2200, transform: `scale(${zoom})` }}>
      <div style={{ width, height, borderRadius: width * 0.13, overflow: "hidden", background: C.night, transform: `rotateY(${tilt * (0.4 + 0.6 * rise)}deg) rotateX(2deg)`, boxShadow: `0 0 0 9px #1C1A29, 0 0 0 11px ${C.outline}, 0 50px 140px rgba(109,91,255,.42)` }}>
        {children}
      </div>
    </div>
  );
};

export const Shot = ({ name, opacity = 1, scale = 1, shiftY = 0 }: { name: string; opacity?: number; scale?: number; shiftY?: number }) => (
  <Img src={staticFile(`screens/${name}.png`)} style={{ position: "absolute", inset: 0, width: "100%", height: "100%", objectFit: "cover", opacity, transform: `scale(${scale}) translateY(${shiftY}px)`, transformOrigin: "50% 0%" }} />
);

/** Small floating label that pops next to a phone. */
export const Chip = ({ text, x, y, at, hold = 60, accent = false }: { text: string; x: number; y: number; at: number; hold?: number; accent?: boolean }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const s = spring({ frame: frame - at, fps, config: { damping: 13, stiffness: 150 } });
  const out = interpolate(frame, [at + hold, at + hold + 10], [1, 0], clamp);
  return (
    <div style={{ position: "absolute", left: x, top: y, transform: `translate(-50%,-50%) scale(${0.5 + 0.5 * s})`, opacity: Math.min(1, s * 1.3) * out, fontFamily, fontWeight: 800, fontSize: 34, color: accent ? "white" : C.snow, padding: "16px 30px", borderRadius: 24, background: accent ? gradient : "rgba(14,13,20,.86)", border: "1.5px solid rgba(255,255,255,.16)", boxShadow: "0 20px 60px rgba(0,0,0,.55), 0 0 40px rgba(124,92,255,.35)", whiteSpace: "nowrap" }}>
      {text}
    </div>
  );
};

/** Soft violet halo that drifts, to keep the background alive. */
export const Halo = ({ x = 1300, y = 540 }: { x?: number; y?: number }) => {
  const frame = useCurrentFrame();
  return <div style={{ position: "absolute", left: x - 700 + Math.sin(frame / 60) * 40, top: y - 700, width: 1400, height: 1400, background: "radial-gradient(circle, rgba(124,92,255,.30), rgba(11,10,20,0) 62%)" }} />;
};
