import { Composition } from "remotion";
import { XmPromo } from "./XmPromo";
import { TOTAL, XmPresentation } from "./presentation/XmPresentation";

export const FPS = 30;

export const Root = () => (
  <>
  <Composition id="XmPromo" component={XmPromo} durationInFrames={30 * FPS} fps={FPS} width={1080} height={1920} />
  <Composition id="XmPresentation" component={XmPresentation} durationInFrames={TOTAL} fps={FPS} width={1920} height={1080} />
  </>
);
