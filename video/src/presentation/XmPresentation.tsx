import React from "react";
import { AbsoluteFill, Audio, Sequence, interpolate, spring, staticFile, useCurrentFrame, useVideoConfig } from "remotion";
import { Background, C, Monogram, Waves, fontFamily } from "../brand";
import { Chip, Halo, Kicker, Phone, Shot, Subtitle, Words, clamp, outCubic, useFade } from "./parts";

const IOS = 1206 / 2622;
const AND = 746 / 1440;
const CAP = 1080 / 2400;
const FPS = 30;

/** Scene lengths in frames; the voice-over lines in [voice] are placed on each scene. */
export const SCENES = { chaos: 135, logo: 105, connexion: 135, avatar: 90, semaine: 180, chants: 240, scene: 150, lecteur: 120, planning: 150, accordeur: 120, progres: 210, piano: 150, responsable: 300, outro: 150 } as const;
const order = ["chaos", "logo", "connexion", "avatar", "semaine", "chants", "scene", "lecteur", "planning", "accordeur", "progres", "piano", "responsable", "outro"] as const;
/** Scenes overlap by this many frames, so each one cross-fades into the next instead of dipping to black. */
const OVERLAP = 10;
export const TOTAL = order.reduce((sum, key) => sum + SCENES[key], 0) - OVERLAP * (order.length - 1);

export const voice = {
  chaos: "Répétition le mardi, service le dimanche, louange le vendredi. Qui sert ? Sur quels chants ?",
  logo: "XperienceMusic. Tout le groupe, au même endroit.",
  connexion: "Ton responsable t'invite. Un code par e-mail, quelques questions, et tu es dans le groupe.",
  avatar: "Choisis ton avatar, ou ta propre photo.",
  semaine: "La setlist de la semaine, publiée par ton responsable. Tu l'écoutes, tu la télécharges, même sans réseau.",
  chants: "Paroles et accords, dans la tonalité qui t'arrange. En chiffres, en Do-Ré-Mi ou en C-D-E.",
  scene: "Sur scène, le mode plein écran défile pour toi.",
  lecteur: "Un lecteur qui te suit partout, écran éteint, avec la boucle pour répéter un passage.",
  planning: "Présent ou absent : tu réponds en deux touches, et l'app te rappelle la veille.",
  accordeur: "Un accordeur guitare et basse intégré. Le micro reste sur ton téléphone.",
  progres: "Pour les chantres : des exercices validés au micro, et ta voix envoyée au responsable, qui te répond.",
  piano: "Au piano, un parcours guidé : accords, gammes, rythme, avec un clavier qui sonne.",
  responsable: "Côté responsable : tu publies la setlist, tu importes un chant depuis accords.app, tu déposes la répétition, tu valides le planning et tu invites ton équipe.",
  outro: "XperienceMusic. Répète mieux. Joue ensemble.",
} as const;

const Text = ({ kicker, title, x = 140, w = 880 }: { kicker: string; title: string; x?: number; w?: number }) => (
  <div style={{ position: "absolute", left: x, top: 330, width: w }}>
    <Kicker label={kicker} />
    <div style={{ marginTop: 34 }}>
      <Words text={title} size={96} delay={8} />
    </div>
  </div>
);

const messages = [
  { text: "Mardi · Répétition", x: 140, y: 170, r: -4, at: -6 },
  { text: "Vendredi · Louange libre", x: 1000, y: 250, r: 3, at: 4 },
  { text: "Dimanche · Service", x: 420, y: 450, r: -2, at: 14 },
  { text: "Qui chante ? Qui joue ?", x: 1120, y: 540, r: 4, at: 26 },
  { text: "Quels chants ? Quelle tonalité ?", x: 160, y: 700, r: 3, at: 38 },
  { text: "Tout le monde est prêt ?", x: 860, y: 770, r: -3, at: 50 },
];

const Chaos = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const out = interpolate(frame, [100, 125], [1, 0], clamp);
  return (
    <AbsoluteFill style={{ opacity: interpolate(frame, [SCENES.chaos - 12, SCENES.chaos], [1, 0], clamp) }}>
      <Halo x={960} y={450} />
      {messages.map((m, i) => {
        const s = spring({ frame: frame - m.at, fps, config: { damping: 12, stiffness: 160 } });
        return (
          <div key={i} style={{ position: "absolute", left: m.x, top: m.y, opacity: Math.min(1, s * 1.5) * out, transform: `translateY(${(1 - s) * 90}px) rotate(${m.r}deg) scale(${0.85 + 0.15 * s}) scale(${1 + (1 - out) * 0.15})`, filter: `blur(${(1 - out) * 14}px)`, fontFamily, fontWeight: 600, fontSize: 40, color: C.snow, padding: "22px 36px", borderRadius: 34, background: i % 2 ? "rgba(109,91,255,.35)" : "rgba(30,28,46,.95)", border: "1.5px solid rgba(255,255,255,.14)", boxShadow: "0 24px 70px rgba(0,0,0,.5)" }}>
            {m.text}
          </div>
        );
      })}
      <Subtitle text={voice.chaos} delay={4} duration={SCENES.chaos} />
    </AbsoluteFill>
  );
};

const Logo = () => {
  const frame = useCurrentFrame();
  const draw = interpolate(frame, [4, 50], [0, 1], { ...clamp, easing: outCubic });
  const word = interpolate(frame, [40, 62], [0, 1], { ...clamp, easing: outCubic });
  return (
    <AbsoluteFill style={{ opacity: useFade(SCENES.logo, 10) }}>
      <Halo x={960} y={430} />
      <div style={{ position: "absolute", top: 150, width: "100%", display: "flex", justifyContent: "center" }}>
        <Monogram size={360} draw={draw} />
      </div>
      <div style={{ position: "absolute", top: 560, width: "100%", textAlign: "center", opacity: word, transform: `translateY(${(1 - word) * 24}px)`, fontFamily }}>
        <div style={{ fontSize: 120, fontWeight: 900, letterSpacing: "0.12em", color: C.snow }}>XPERIENCE</div>
        <div style={{ fontSize: 54, fontWeight: 800, letterSpacing: "1em", marginTop: 6, backgroundImage: "linear-gradient(90deg,#B46CFF,#3D7BFF)", WebkitBackgroundClip: "text", color: "transparent" }}>MUSIC</div>
      </div>
      <div style={{ position: "absolute", top: 830, left: 0 }}>
        <Waves width={1920} height={150} reveal={interpolate(frame, [20, 70], [0, 1], clamp)} />
      </div>
      <Subtitle text={voice.logo} delay={30} duration={SCENES.logo} />
    </AbsoluteFill>
  );
};

const Connexion = () => (
  <AbsoluteFill style={{ opacity: useFade(SCENES.connexion) }}>
    <Halo x={500} />
    <Phone x={560} y={475} height={840} aspect={IOS} tilt={6} duration={SCENES.connexion}><Shot name="connexion" /></Phone>
    <div style={{ position: "absolute", left: 1010, top: 330, width: 800 }}>
      <Kicker label="CONNEXION" />
      <div style={{ marginTop: 34 }}><Words text="Une invitation. Un code. [C'est parti.]" size={80} delay={8} /></div>
    </div>
    <Chip text="Invité par ton responsable" x={1330} y={730} at={34} hold={90} />
    <Chip text="Code à 6 chiffres par e-mail" x={1360} y={810} at={56} hold={74} accent />
    <Chip text="Prénom · rôle · voix · niveau" x={1360} y={890} at={78} hold={46} />
    <Subtitle text={voice.connexion} duration={SCENES.connexion} />
  </AbsoluteFill>
);

const Semaine = () => (
  <AbsoluteFill style={{ opacity: useFade(SCENES.semaine) }}>
    <Halo x={1380} />
    <Text kicker="CETTE SEMAINE" title="La [setlist] est là." />
    <Phone x={1380} y={475} height={840} aspect={IOS} duration={SCENES.semaine}><Shot name="semaine" /></Phone>
    <Chip text="Répétition · mardi" x={930} y={650} at={50} hold={110} />
    <Chip text="Service · dimanche" x={930} y={730} at={70} hold={90} />
    <Chip text="Tout écouter ▶" x={1010} y={360} at={100} hold={70} accent />
    <Chip text="Hors ligne ✓" x={1730} y={860} at={120} hold={50} accent />
    <Subtitle text={voice.semaine} duration={SCENES.semaine} />
  </AbsoluteFill>
);

const Chants = () => {
  const frame = useCurrentFrame();
  const a = interpolate(frame, [70, 82], [0, 1], clamp);
  const b = interpolate(frame, [130, 142], [0, 1], clamp);
  const c = interpolate(frame, [180, 192], [0, 1], clamp);
  const label = frame < 130 ? "1 · 4 · 5" : frame < 180 ? "Do · Ré · Mi" : "C · D · E";
  return (
    <AbsoluteFill style={{ opacity: useFade(SCENES.chants) }}>
      <Halo x={500} />
      <Phone x={560} y={475} height={840} aspect={IOS} tilt={6} duration={SCENES.chants}>
        <Shot name="chants" />
        <div style={{ position: "absolute", inset: 0, opacity: a }}><Shot name="chant-nashville" /></div>
        <div style={{ position: "absolute", inset: 0, opacity: b }}><Shot name="chant-solfege" /></div>
        <div style={{ position: "absolute", inset: 0, opacity: c }}><Shot name="chant-lettres" /></div>
      </Phone>
      <div style={{ position: "absolute", left: 1010, top: 330, width: 800 }}>
        <Kicker label="LES CHANTS" />
        <div style={{ marginTop: 34 }}><Words text="Dans la tonalité [qui t'arrange]." size={92} delay={8} /></div>
      </div>
      {frame > 78 && <Chip text={`Notation · ${label}`} x={1400} y={720} at={78} hold={200} accent />}
      <Chip text="Transposition  − Ré +" x={1400} y={830} at={96} hold={170} />
      <Chip text="Cherche aussi dans les paroles" x={1400} y={760} at={20} hold={52} accent />
      <Subtitle text={voice.chants} duration={SCENES.chants} />
    </AbsoluteFill>
  );
};

const Scene = () => (
  <AbsoluteFill style={{ opacity: useFade(SCENES.scene) }}>
    <Halo x={1380} />
    <Text kicker="MODE SCÈNE" title="Les paroles [défilent] pour toi." />
    <Phone x={1380} y={475} height={840} aspect={IOS} duration={SCENES.scene}>
      <Shot name="chant-nashville" />
      <div style={{ position: "absolute", inset: 0, opacity: interpolate(useCurrentFrame(), [28, 40], [0, 1], clamp) }}><Shot name="scene" /></div>
    </Phone>
    <Chip text="Plein écran" x={1000} y={400} at={30} hold={100} />
    <Chip text="Défilement auto ▶" x={1000} y={760} at={55} hold={80} accent />
    <Chip text="A−   A+" x={1000} y={850} at={75} hold={60} />
    <Subtitle text={voice.scene} duration={SCENES.scene} />
  </AbsoluteFill>
);

const Lecteur = () => (
  <AbsoluteFill style={{ opacity: useFade(SCENES.lecteur) }}>
    <Halo x={500} />
    <Phone x={560} y={475} height={840} aspect={IOS} tilt={6} duration={SCENES.lecteur}>
      <Shot name="semaine-mini" />
      <div style={{ position: "absolute", inset: 0, opacity: interpolate(useCurrentFrame(), [34, 46], [0, 1], clamp) }}><Shot name="lecteur" /></div>
    </Phone>
    <div style={{ position: "absolute", left: 1010, top: 330, width: 800 }}>
      <Kicker label="ÉCOUTE" />
      <div style={{ marginTop: 34 }}><Words text="Il te suit [partout]." size={96} delay={8} /></div>
    </div>
    <Chip text="Écran éteint ✓" x={1300} y={760} at={46} hold={70} accent />
    <Chip text="Boucle A–B" x={1250} y={840} at={62} hold={54} />
    <Chip text="Vitesse 0,75×" x={1300} y={920} at={78} hold={38} />
    <Subtitle text={voice.lecteur} duration={SCENES.lecteur} />
  </AbsoluteFill>
);

const Planning = () => (
  <AbsoluteFill style={{ opacity: useFade(SCENES.planning) }}>
    <Halo x={1380} />
    <Text kicker="PLANNING" title="Présent ou [absent] ?" />
    <Phone x={1380} y={475} height={840} aspect={CAP} duration={SCENES.planning}><Shot name="captures-android/planning-membre-mes-dispos" /></Phone>
    <Chip text="Mes dispos" x={760} y={700} at={34} hold={100} accent />
    <Chip text="Je sers ✓  ·  Pas dispo ✗" x={820} y={780} at={54} hold={80} />
    <Chip text="Rôles manquants signalés" x={820} y={860} at={70} hold={20} />
    <Chip text="🔔 Rappel la veille" x={760} y={860} at={90} hold={50} accent />
    <Subtitle text={voice.planning} duration={SCENES.planning} />
  </AbsoluteFill>
);

/** Crossfades through [shots] (name + start frame), each one lasting until the next starts. */
const Reel = ({ shots }: { shots: { name: string; at: number }[] }) => {
  const frame = useCurrentFrame();
  return (
    <>
      {shots.map((shot, i) => {
        const next = shots[i + 1]?.at ?? 1e9;
        const opacity = i === 0 ? interpolate(frame, [next - 8, next + 4], [1, 0], clamp) : interpolate(frame, [shot.at - 8, shot.at + 4, next - 8, next + 4], [0, 1, 1, 0], clamp);
        return <div key={shot.name} style={{ position: "absolute", inset: 0, opacity }}><Shot name={shot.name} /></div>;
      })}
    </>
  );
};

const Side = ({ kicker, title, x = 1010, size = 92 }: { kicker: string; title: string; x?: number; size?: number }) => (
  <div style={{ position: "absolute", left: x, top: 330, width: 800 }}>
    <Kicker label={kicker} />
    <div style={{ marginTop: 34 }}><Words text={title} size={size} delay={8} /></div>
  </div>
);

const Avatar = () => (
  <AbsoluteFill style={{ opacity: useFade(SCENES.avatar) }}>
    <Halo x={1380} />
    <Text kicker="TON PROFIL" title="Ton [avatar], ou ta photo." />
    <Phone x={1380} y={475} height={840} aspect={CAP} duration={SCENES.avatar}><Shot name="captures-android/avatar-choix" /></Phone>
    <Chip text="Avatars illustrés" x={1000} y={700} at={30} hold={50} accent />
    <Chip text="Importer une photo" x={1010} y={790} at={46} hold={34} />
    <Subtitle text={voice.avatar} duration={SCENES.avatar} />
  </AbsoluteFill>
);

const Accordeur = () => (
  <AbsoluteFill style={{ opacity: useFade(SCENES.accordeur) }}>
    <Halo x={500} />
    <Phone x={560} y={475} height={840} aspect={CAP} tilt={6} duration={SCENES.accordeur}><Shot name="captures-android/accordeur-corde-A2" /></Phone>
    <Side kicker="ACCORDEUR" title="Accorde ta [guitare]. Ou ta basse." size={86} />
    <Chip text="Guitare · drop D · basse" x={1300} y={740} at={30} hold={90} />
    <Chip text="Joue une corde à vide" x={1280} y={830} at={50} hold={70} accent />
    <Chip text="Analysé sur ton téléphone" x={1310} y={920} at={70} hold={50} />
    <Subtitle text={voice.accordeur} duration={SCENES.accordeur} />
  </AbsoluteFill>
);

const Progres = () => (
  <AbsoluteFill style={{ opacity: useFade(SCENES.progres) }}>
    <Halo x={1380} />
    <Text kicker="MA PROGRESSION" title="Chante. Le micro [valide]." />
    <Phone x={1380} y={475} height={840} aspect={CAP} duration={SCENES.progres}>
      <Reel shots={[{ name: "captures-android/progression", at: 0 }, { name: "captures-android/progression-exercice-au-micro", at: 70 }, { name: "captures-android/progression-ma-voix-chants-semaine", at: 140 }]} />
    </Phone>
    <Chip text="Justesse · tenue de note" x={960} y={700} at={34} hold={64} accent />
    <Chip text="Rien n'est enregistré" x={940} y={790} at={50} hold={50} />
    <Chip text="Ta voix sur le chant de la semaine" x={1010} y={700} at={146} hold={56} accent />
    <Chip text="Le responsable te répond" x={960} y={790} at={160} hold={44} />
    <Subtitle text={voice.progres} duration={SCENES.progres} />
  </AbsoluteFill>
);

const Piano = () => (
  <AbsoluteFill style={{ opacity: useFade(SCENES.piano) }}>
    <Halo x={500} />
    <Phone x={560} y={475} height={840} aspect={CAP} tilt={6} duration={SCENES.piano}>
      <Reel shots={[{ name: "captures-android/piano-parcours-accueil", at: 0 }, { name: "captures-android/piano-clavier-sonore-verifie", at: 70 }]} />
    </Phone>
    <Side kicker="PIANO" title="Un parcours [guidé], clavier sonore." size={84} />
    <Chip text="Accords · gammes · rythme" x={1290} y={760} at={34} hold={90} />
    <Chip text="Activité réussie ✓" x={1250} y={860} at={86} hold={50} accent />
    <Subtitle text={voice.piano} duration={SCENES.piano} />
  </AbsoluteFill>
);

const Responsable = () => {
  const names = ["responsable-publier-setlist", "responsable-editeur-chant-import-accords", "responsable-deposer-repetition", "planning-responsable-valider-mois", "responsable-membres-du-groupe"];
  const labels = ["Publier la setlist", "Importer depuis accords.app", "Déposer la répétition", "Valider le mois", "Inviter · rôles"];
  return (
    <AbsoluteFill style={{ opacity: useFade(SCENES.responsable) }}>
      <Halo x={1380} />
      <Text kicker="RESPONSABLE" title="Tu [pilotes] tout le groupe." />
      <Phone x={1380} y={475} height={840} aspect={CAP} duration={SCENES.responsable}>
        <Reel shots={names.map((n, i) => ({ name: `captures-android/${n}`, at: i * 60 }))} />
      </Phone>
      {labels.map((label, i) => (
        <Chip key={label} text={label} x={1000} y={720} at={i * 60 + 10} hold={46} accent />
      ))}
      <Subtitle text={voice.responsable} duration={SCENES.responsable} />
    </AbsoluteFill>
  );
};

const Outro = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const rise = (delay: number) => spring({ frame: frame - delay, fps, config: { damping: 200 } });
  const fan = (index: number, name: string, aspect: number) => {
    const s = rise(10 + index * 8);
    const h = index === 1 ? 740 : 600;
    return (
      <Phone key={name} x={1400 + (index - 1) * 235} y={index === 1 ? 470 : 520} height={h} aspect={aspect} enter={10 + index * 8} tilt={(index - 1) * -10} push={0.02} duration={SCENES.outro}>
        <Shot name={name} opacity={s} />
      </Phone>
    );
  };
  return (
    <AbsoluteFill style={{ opacity: useFade(SCENES.outro, 14) }}>
      <Halo x={1380} />
      <div style={{ position: "absolute", left: 140, top: 300 }}>
        <Monogram size={170} draw={1} />
        <div style={{ marginTop: 20 }}><Words text="Répète mieux." size={104} delay={6} /></div>
        <Words text="[Joue ensemble.]" size={104} delay={22} />
        <div style={{ fontFamily, fontWeight: 600, fontSize: 38, color: C.mist, marginTop: 40, opacity: interpolate(frame, [50, 70], [0, 1], clamp) }}>
          Android et iPhone · XperienceMusic
        </div>
      </div>
      {fan(0, "chants", IOS)}
      {fan(2, "progression", IOS)}
      {fan(1, "semaine", IOS)}
      <Subtitle text={voice.outro} delay={6} duration={SCENES.outro} />
    </AbsoluteFill>
  );
};

const scenes = { chaos: Chaos, logo: Logo, connexion: Connexion, avatar: Avatar, semaine: Semaine, chants: Chants, scene: Scene, lecteur: Lecteur, planning: Planning, accordeur: Accordeur, progres: Progres, piano: Piano, responsable: Responsable, outro: Outro };

export const XmPresentation = ({ voiceFile }: { voiceFile?: string }) => {
  let from = 0;
  return (
    <AbsoluteFill>
      <Background />
      {order.map((key) => {
        const Scene = scenes[key];
        const start = from;
        from += SCENES[key] - OVERLAP;
        return (
          <Sequence key={key} from={start} durationInFrames={SCENES[key]}>
            <Scene />
          </Sequence>
        );
      })}
      <Audio src={staticFile(voiceFile ? "audio/musique-elevenlabs.mp3" : "audio/fond.m4a")} volume={(f) => (voiceFile ? 0.26 : 0.5) * interpolate(f, [TOTAL - 45, TOTAL - 1], [1, 0], clamp)} />
      {voiceFile && <Audio src={staticFile(voiceFile)} />}
    </AbsoluteFill>
  );
};
export { FPS };
