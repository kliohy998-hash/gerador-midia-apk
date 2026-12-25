# Gerador de Midias (APK real para Android)

App Android original e leve, em portugues, feito para o Play (12 anos), com bloqueio permanente de conteudo 18+.

## O que faz de verdade no aparelho

- **Imagem:** gera um arquivo PNG desenhado por codigo no aparelho, a partir do pedido e do estilo.
- **Musica:** gera um arquivo WAV sintetizado no aparelho (melodia, baixo e ritmo conforme o pedido/estilo) e toca com Ouvir.
- **Video:** gera um arquivo MP4 de verdade com MediaCodec (quadros animados da cena), e toca dentro do app.
- **Minhas criacoes:** lista, abre, apaga e salva o arquivo no aparelho (Fotos/Musica/Filmes via MediaStore).
- **Publicadas:** feed dentro do proprio app. Publicar/despublicar, curtir 1 vez por criacao e denunciar (denunciada sai do feed e nao republica).
- **Bloqueio 18+:** filtro em portugues e ingles conferido **antes de gerar** e **de novo antes de publicar** (sexual/nudez, gore e violencia pesada, drogas/alcool e palavroes pesados).

## Imagem por IA (opcional)

Existe uma opcao "Usar imagem por IA" somente para Imagem. Ela so funciona se um **adulto** colar a propria chave de API dentro do app (guardada so no aparelho, em SharedPreferences). Nenhuma chave vai embutida no APK, nenhuma conta e criada pelo app e nenhum credito ilimitado e prometido. Se a IA responder erro, o erro aparece na tela exatamente como veio - nada e fingido.

## Limites honestos

- Sem chave de IA, a imagem e uma **cena local gerada por codigo** (PNG), nao uma foto por IA. Esta escrito na tela do app.
- O feed e **dentro do app** (neste aparelho), nao e uma loja externa nem uma rede publica.
- Build de depuracao (debug) para testar no Galaxy A32 com um adulto por perto, antes de qualquer publicacao.
- Instalacao de APK de fora da Play Store pede adulto e pode mostrar o aviso do Play Protect.

## Build

O APK e compilado no GitHub Actions (workflow `Build Gerador de Midias APK`): `./gradlew :app:assembleDebug`, artifact `GeradorMidia-1.0.0-debug-apk`.

Package: `com.play.geradormidia` - minSdk 26, targetSdk 35, versionName 1.0.0, sem dependencias externas.
