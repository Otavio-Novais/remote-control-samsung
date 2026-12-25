# Controle TV

Controle remoto por infravermelho para TVs Samsung. Sem anúncios e sem permissão de internet.

**Baixar:** [controle-tv.apk](https://github.com/Otavio-Novais/remote-control-samsung/releases/latest/download/controle-tv.apk) (Android 8 ou mais novo, com emissor infravermelho)

## Como usar

- Segure volume, canal ou uma direção para repetir.
- Se a TV não ligar com um toque, segure a tecla de ligar para enviar o código alternativo (`E6`).
- Segure Netflix, Prime Video ou Globoplay para trocar o código. O Globoplay vem sem código, porque não encontrei um publicado.

## Como funciona

O app usa o `ConsumerIrManager` do Android para enviar quadros Samsung32 em 38 kHz, no endereço `0x07`. Os códigos ficam em `Samsung32.kt`.

## Compilar

Cada push na `main` roda os testes, gera o APK e publica uma release pelo GitHub Actions. Localmente, use `gradle assembleDebug` com o Android SDK 35.

A `debug.keystore` é pública de propósito: ela mantém a mesma assinatura entre os APKs, para que um atualize o outro. Não a use para publicar em loja.

Projeto independente, sem vínculo com a Samsung.
