# Gerador de Midias (APK real para Android)

App Android original e leve, em portugues, feito para o Play (12 anos), com bloqueio permanente de conteudo 18+.

## O que faz de verdade no aparelho

- **Imagem por IA real (padrao):** pede a imagem na internet ao provedor Pollinations (text-to-image, sem chave embutida), salva o JPEG/PNG retornado no aparelho e mostra na tela. Precisa de internet; sem chave o provedor limita a 1 imagem a cada 45 segundos por rede (o app espera o tempo pedido e tenta 1 vez de novo). Se um adulto salvar a propria chave Gemini dentro do app, essa chave do adulto e usada. Se a IA falhar, o app gera uma imagem local e rotula como LOCAL - nunca finge IA.
- **Musica LOCAL (nao IA):** gera um arquivo WAV sintetizado no aparelho (melodia, baixo e ritmo conforme o pedido/estilo) e toca com Ouvir. Nenhum provedor de musica por IA sem chave foi ligado (ver limites).
- **Video LOCAL (nao IA, sem som):** gera um arquivo MP4 de verdade com MediaCodec (quadros animados da cena) e toca dentro do app. Nenhum provedor de video por IA sem chave foi ligado (ver limites).
- **Minhas criacoes:** lista, abre, apaga e salva o arquivo no aparelho (Fotos/Musica/Filmes via MediaStore).
- **Publicadas:** feed dentro do proprio app. Publicar/despublicar, curtir 1 vez por criacao e denunciar (denunciada sai do feed e nao republica).
- **Bloqueio 18+:** filtro em portugues e ingles conferido **antes de gerar** e **de novo antes de publicar** (sexual/nudez, gore e violencia pesada, drogas/alcool e palavroes pesados).

## Imagem por IA real (padrao, sem chave embutida)

A opcao "Usar imagem por IA real na internet" vem marcada para Imagem e usa o endpoint publico do Pollinations text-to-image (`image.pollinations.ai/prompt/...?model=flux`), testado ao vivo na construcao em 25 dez 2026: HTTP 200 `image/jpeg` a partir do pedido seguro do app, sem nenhuma chave, token ou conta embutidos no APK ou na fonte. O endpoint novo `gen.pollinations.ai` exige chave (HTTP 401 sem chave nos testes) e por isso NAO e usado.

Limite honesto do provedor sem chave, observado ao vivo: HTTP 402 `FREE_LIMIT` = 1 imagem a cada 45 segundos por rede, com tempo de espera na resposta. O app le esse tempo, espera e tenta 1 vez de novo; depois disso, ou se a internet falhar, gera imagem local rotulada como LOCAL. Nada de ilimitado prometido: o provedor pode limitar, falhar ou mudar o endpoint.

Separado disso, se um **adulto** colar a propria chave Gemini dentro do app (guardada so no aparelho), o app usa a chave do adulto para imagem. Chave nunca vai no chat, nunca vai embutida e nenhuma conta e criada pelo app.

## Limites honestos

- Imagem por IA depende do provedor na internet (Pollinations sem chave, 1 a cada 45 s por rede nos testes, ou chave Gemini de um adulto salva no aparelho). Sem internet ou se o provedor falhar/limitar alem da nova tentativa, a imagem e **local** (PNG por codigo) e esta rotulada como LOCAL na tela e no cartao.
- Musica e **local** (WAV sintetizado no aparelho, nao IA) e video e **local sem som** (MP4 no aparelho, nao IA): os provedores `gen.pollinations.ai` de video/audio exigem chave nos testes (video HTTP 401 sem chave; audio lista modelos de voz/TTS/transcricao e musica que exigem chave/conta), entao nenhum deles foi ligado nem fingido.
- Cada cartao mostra a origem de verdade: IA real, IA com chave do adulto, ou LOCAL.
- O feed e **dentro do app** (neste aparelho), nao e uma loja externa nem uma rede publica.
- Build de depuracao (debug) para testar no Galaxy A32 com um adulto por perto, antes de qualquer publicacao.
- Instalacao de APK de fora da Play Store pede adulto e pode mostrar o aviso do Play Protect.

## Build

O APK e compilado no GitHub Actions (workflow `Build Gerador de Midias APK`): `./gradlew :app:assembleDebug`, artifact `GeradorMidia-1.1.0-debug-apk`.

Package: `com.play.geradormidia` - minSdk 26, targetSdk 35, versionName 1.1.0, sem dependencias externas.
