
"use client";

import { useState } from "react";

const rooms = [
  { name: "Recepción", icon: "🛎️", description: "Bienvenida y registro de mascotas." },
  { name: "Consultorio veterinario", icon: "🩺", description: "Evaluación y diagnóstico de pacientes." },
  { name: "Sala de atención", icon: "🐾", description: "Espacio de cuidado y tratamiento." },
];

export default function BioScan() {
  const [selected, setSelected] = useState(0);

  return (
    <section id="bioscan" className="bg-slate-950 px-5 py-24 text-white">
      <div className="mx-auto max-w-7xl">
        <div className="text-center">
          <span className="text-sm font-bold tracking-widest text-teal-400">
            HEALTHY PETS · BIOSCAN 3D
          </span>
          <h2 className="mt-4 text-4xl font-bold sm:text-5xl">
            Explora nuestra clínica
            <span className="block text-teal-400">en 3 dimensiones</span>
          </h2>
          <p className="mx-auto mt-4 max-w-2xl text-slate-300">
            Recorre los diferentes ambientes de nuestra veterinaria y descubre
            dónde cuidamos a tu mascota.
          </p>
        </div>

        <div className="mt-12 grid gap-8 lg:grid-cols-[1fr_300px]">
          <div className="overflow-hidden rounded-3xl border border-teal-400/30 bg-gradient-to-br from-teal-950 to-slate-900 p-5 sm:p-10">
            <div className="mb-5 flex items-center justify-between">
              <span className="text-sm font-semibold text-teal-200">
                VISTA 3D · {rooms[selected].name.toUpperCase()}
              </span>
              <span className="rounded-full bg-emerald-400/10 px-3 py-1 text-xs text-emerald-300">
                DEMOSTRACIÓN INTERACTIVA
              </span>
            </div>

            <div className="relative mx-auto flex min-h-[330px] items-center justify-center overflow-hidden rounded-2xl bg-slate-950/60 p-5">
              <div
                className="relative w-full max-w-xl transition-transform duration-500"
                style={{ perspective: "900px" }}
              >
                <div
                  className="relative mx-auto h-52 w-4/5 border-2 border-teal-300/50 bg-gradient-to-br from-slate-600 to-slate-800 shadow-2xl"
                  style={{ transform: "rotateY(-8deg) rotateX(3deg)" }}
                >
                  <div className="absolute inset-x-0 top-0 h-7 bg-teal-500/30" />
                  <div className="absolute left-5 top-12 h-20 w-24 rounded-lg border-4 border-slate-400 bg-sky-300/20">
                    <div className="h-full bg-gradient-to-b from-sky-300/30 to-teal-400/20" />
                  </div>
                  <div className="absolute right-6 top-12 h-28 w-20 rounded-t-xl border-2 border-teal-200/40 bg-teal-500/20" />
                  <div className="absolute bottom-0 left-0 h-8 w-full bg-teal-500/20" />
                  <div className="absolute bottom-10 left-1/2 -translate-x-1/2 text-5xl">
                    {selected === 0 ? "🛎️" : selected === 1 ? "🩺" : "🐕"}
                  </div>
                  <div className="absolute bottom-2 left-1/2 -translate-x-1/2 whitespace-nowrap text-xs font-bold tracking-widest text-teal-200">
                    HEALTHY PETS
                  </div>
                </div>
                <div className="mx-auto h-12 w-4/5 bg-gradient-to-b from-teal-400/20 to-transparent" />
              </div>
            </div>

            <h3 className="mt-6 text-center text-2xl font-bold">
              {rooms[selected].icon} {rooms[selected].name}
            </h3>
            <p className="mt-2 text-center text-slate-300">
              {rooms[selected].description}
            </p>
          </div>

          <div className="space-y-4">
            <h3 className="text-lg font-bold">Selecciona un ambiente</h3>
            {rooms.map((room, index) => (
              <button
                key={room.name}
                onClick={() => setSelected(index)}
                className={`w-full rounded-2xl border p-5 text-left transition ${
                  selected === index
                    ? "border-teal-400 bg-teal-400/15"
                    : "border-white/10 bg-white/5 hover:border-teal-400/50"
                }`}
              >
                <span className="text-2xl">{room.icon}</span>
                <span className="mt-2 block font-bold">{room.name}</span>
                <span className="mt-1 block text-sm text-slate-400">
                  {room.description}
                </span>
              </button>
            ))}
          </div>
        </div>
      </div>
    </section>
  );
}