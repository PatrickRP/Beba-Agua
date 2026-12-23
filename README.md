# Beba Água (Wear OS)

Vibra no relógio a cada X minutos (padrão 30, de 10 a 180). App + Tile.

Junto com a vibração, uma animação de água acende a tela por 20 segundos (toque para fechar e parar a vibração). Ela depende da permissão de notificações. Se você estiver usando outro app na hora, o sistema pode mostrar só a notificação.

## Gerar o APK

- **Android Studio**: abra a pasta, espere o sync e rode no relógio.
- **Terminal** (JDK 17 + Android SDK): `./gradlew assembleDebug`
- **GitHub**: suba o projeto num repositório; o workflow "Gerar APK" roda no push e deixa o APK em Actions > execução > Artifacts.

O APK sai em `app/build/outputs/apk/debug/app-debug.apk`.

## Instalar no relógio

1. No relógio: Configurações > Sobre o relógio > Informações do software > toque 5x em "Versão do software".
2. Configurações > Opções do desenvolvedor > ative Depuração ADB e Depuração sem fio (relógio e PC no mesmo Wi-Fi).
3. Em Depuração sem fio > Parear novo dispositivo, use o IP:porta e o código exibidos:

```
adb pair IP:PORTA_DE_PAREAMENTO
adb connect IP:PORTA
adb -s IP:PORTA install -r app-debug.apk
```

A porta de `connect` é a da tela principal de Depuração sem fio, diferente da de pareamento.

4. Abra "Beba Água" uma vez e toque em Iniciar. Para o Tile: deslize até o fim dos blocos, edite e adicione "Beba Água".
5. Desligue a depuração depois; ela gasta bateria.
