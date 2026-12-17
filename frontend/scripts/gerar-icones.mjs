// Gera os ícones provisórios do Validade: quadrado verde (#1f7a3d) com um "V" branco.
// Usa só módulos nativos do Node (zlib e fs), sem dependência.
//
// Uso (dentro de frontend/):  node scripts/gerar-icones.mjs
// Os PNGs vão para public/ e são commitados. Para trocar o ícone, mude o desenho
// abaixo (ou substitua os PNGs) e rode de novo.

import { writeFileSync } from 'node:fs'
import { deflateSync, crc32 } from 'node:zlib'

const VERDE = [0x1f, 0x7a, 0x3d]
const BRANCO = [0xff, 0xff, 0xff]

// Desenho do "V" em coordenadas de 0 a 1. Mesmo desenho de public/favicon.svg
// (lá em escala 0 a 100).
const V = {
  pontos: [
    [0.28, 0.27],
    [0.5, 0.75],
    [0.72, 0.27],
  ],
  espessura: 0.12,
}

const ICONES = [
  { arquivo: 'icone-192.png', tamanho: 192, escala: 1 },
  { arquivo: 'icone-512.png', tamanho: 512, escala: 1 },
  // Maskable: o sistema pode recortar o ícone em círculo. A área segura é um
  // círculo de raio 40% do lado; o V é reduzido para ficar bem dentro dela.
  { arquivo: 'icone-maskable-512.png', tamanho: 512, escala: 0.75 },
  { arquivo: 'apple-touch-icon.png', tamanho: 180, escala: 1 },
]

const AMOSTRAS = 4 // 4x4 amostras por pixel para suavizar as bordas

function distanciaAoSegmento(px, py, [ax, ay], [bx, by]) {
  const dx = bx - ax
  const dy = by - ay
  const t = Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)))
  return Math.hypot(px - (ax + t * dx), py - (ay + t * dy))
}

function dentroDoV(x, y, escala) {
  // Reduz o desenho em torno do centro.
  const ux = 0.5 + (x - 0.5) / escala
  const uy = 0.5 + (y - 0.5) / escala
  const raio = V.espessura / 2
  const [p0, p1, p2] = V.pontos
  return distanciaAoSegmento(ux, uy, p0, p1) <= raio || distanciaAoSegmento(ux, uy, p1, p2) <= raio
}

function desenhar(tamanho, escala) {
  // Cada linha do PNG começa com o byte de filtro (0 = nenhum), seguido de RGB.
  const linha = 1 + tamanho * 3
  const dados = Buffer.alloc(linha * tamanho)
  for (let y = 0; y < tamanho; y++) {
    dados[y * linha] = 0
    for (let x = 0; x < tamanho; x++) {
      let cobertura = 0
      for (let sy = 0; sy < AMOSTRAS; sy++) {
        for (let sx = 0; sx < AMOSTRAS; sx++) {
          const fx = (x + (sx + 0.5) / AMOSTRAS) / tamanho
          const fy = (y + (sy + 0.5) / AMOSTRAS) / tamanho
          if (dentroDoV(fx, fy, escala)) cobertura++
        }
      }
      const a = cobertura / (AMOSTRAS * AMOSTRAS)
      const i = y * linha + 1 + x * 3
      for (let c = 0; c < 3; c++) {
        dados[i + c] = Math.round(VERDE[c] * (1 - a) + BRANCO[c] * a)
      }
    }
  }
  return dados
}

function bloco(tipo, conteudo) {
  const tamanho = Buffer.alloc(4)
  tamanho.writeUInt32BE(conteudo.length)
  const tipoEConteudo = Buffer.concat([Buffer.from(tipo, 'ascii'), conteudo])
  const crc = Buffer.alloc(4)
  crc.writeUInt32BE(crc32(tipoEConteudo))
  return Buffer.concat([tamanho, tipoEConteudo, crc])
}

function png(tamanho, escala) {
  const assinatura = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a])
  const ihdr = Buffer.alloc(13)
  ihdr.writeUInt32BE(tamanho, 0) // largura
  ihdr.writeUInt32BE(tamanho, 4) // altura
  ihdr[8] = 8 // bits por canal
  ihdr[9] = 2 // RGB, sem transparência
  ihdr[10] = 0 // compressão
  ihdr[11] = 0 // filtro
  ihdr[12] = 0 // sem entrelaçamento
  return Buffer.concat([
    assinatura,
    bloco('IHDR', ihdr),
    bloco('IDAT', deflateSync(desenhar(tamanho, escala), { level: 9 })),
    bloco('IEND', Buffer.alloc(0)),
  ])
}

for (const { arquivo, tamanho, escala } of ICONES) {
  const destino = new URL(`../public/${arquivo}`, import.meta.url)
  writeFileSync(destino, png(tamanho, escala))
  console.log(`gerado public/${arquivo} (${tamanho}x${tamanho})`)
}
