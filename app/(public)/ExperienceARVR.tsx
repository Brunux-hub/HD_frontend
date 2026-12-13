
"use client";

import { useState } from "react";

export default function ExperienceARVR() {
  const [mode, setMode] = useState<"vr" | "ar">("vr");
  const [fullscreen, setFullscreen] = useState(false);

  return (
    <section
      id="experiencia-ar-vr"
      className="bg-slate-950 px-5 py-20 text-white"
    >
      <div className="mx-auto max-w-7xl">
        <div className="mb-10 text-center">
          <span className="rounded-full border border-teal-400/30 bg-teal-400/10 px-4 py-2 text-sm text-teal-300">
            INNOVACIÃ“N HEALTHY PETS
          </span>

          <h2 className="mt-6 text-3xl font-bold sm:text-5xl">
            Explora nuestra veterinaria
            <span className="block text-teal-400">
              en AR y VR
            </span>
          </h2>

          <p className="mx-auto mt-5 max-w-2xl text-slate-300">
            Explora un entorno tridimensional interactivo y descubre
            una nueva forma de conocer Healthy Pets.
          </p>
        </div>

        <div className="mx-auto max-w-6xl overflow-hidden rounded-3xl border border-teal-400/20 bg-slate-900 shadow-2xl">
          <div className="flex flex-wrap gap-3 border-b border-white/10 p-5">
            <button
              onClick={() => setMode("vr")}
              className={`rounded-full px-6 py-3 font-semibold transition ${
                mode === "vr"
                  ? "bg-teal-400 text-slate-950"
                  : "bg-white/10 text-white hover:bg-white/20"
              }`}
            >
              ðŸ¥½ Realidad virtual
            </button>

            <button
              onClick={() => setMode("ar")}
              className={`rounded-full px-6 py-3 font-semibold transition ${
                mode === "ar"
                  ? "bg-teal-400 text-slate-950"
                  : "bg-white/10 text-white hover:bg-white/20"
              }`}
            >
              ðŸ“± Realidad aumentada
            </button>
          </div>

          {mode === "vr" ? (
            <div className="bg-slate-950 p-3 sm:p-5">
              <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
                <div>
                  <h3 className="text-xl font-bold text-teal-300">
                    Recorrido virtual 3D
                  </h3>
                  <p className="mt-1 text-sm text-slate-400">
                    Arrastra para girar y utiliza la rueda para acercar.
                  </p>
                </div>

                <span className="rounded-full bg-emerald-400/10 px-3 py-2 text-xs text-emerald-300">
                  MODELO 3D INTERACTIVO
                </span>
              </div>

              <iframe
                src="/healthy-pets-3d/healthy-pets-3d/index.html"
                title="Recorrido virtual 3D Healthy Pets"
                className={`w-full rounded-2xl border border-teal-400/20 bg-slate-900 transition-all ${
                  fullscreen ? "h-[80vh]" : "h-[550px] sm:h-[650px]"
                }`}
                allow="fullscreen; xr-spatial-tracking"
                allowFullScreen
              />

              <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
                <p className="text-sm text-slate-400">
                  Healthy Pets Â· ExploraciÃ³n tridimensional
                </p>

                <button
                  onClick={() => setFullscreen(!fullscreen)}
                  className="rounded-full border border-teal-400/40 px-5 py-2 text-sm font-semibold text-teal-300 transition hover:bg-teal-400/10"
                >
                  {fullscreen ? "Reducir vista" : "Ampliar experiencia"}
                </button>
              </div>
            </div>
          ) : (
            <div className="flex min-h-[450px] flex-col items-center justify-center bg-gradient-to-br from-teal-950 to-slate-950 p-8 text-center">
              <div className="mb-6 text-7xl">ðŸ“±</div>

              <h3 className="text-2xl font-bold">
                Realidad aumentada
              </h3>

              <p className="mt-4 max-w-xl leading-7 text-slate-300">
                La experiencia de realidad aumentada permitirÃ¡ visualizar
                un modelo 3D de Healthy Pets sobre el entorno fÃ­sico
                utilizando la cÃ¡mara de un dispositivo compatible.
              </p>

              <div className="mt-6 max-w-xl rounded-2xl border border-amber-300/20 bg-amber-400/10 p-5 text-sm text-amber-100">
                Para habilitar AR real necesitamos integrar un modelo
                compatible GLB o USDZ y desarrollar la visualizaciÃ³n
                mediante WebXR o tecnologÃ­a AR compatible.
              </div>
            </div>
          )}
        </div>
      </div>
    </section>
  );
}

