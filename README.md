# Zoo Sticker Chat 🐾

App Android ispirata all'app **Zoo** di Miraculous Ladybug: profili a tema animale (community),
sfondi con il simbolo del miracolo scelto, **sticker con audio** e chat tra ID.

## Cosa fa

- **Onboarding**: scegli nome e community animale (🐞 Coccinella, 🐈‍⬛ Chat Noir, 🦋 Farfalla,
  🐝 Ape, 🦊 Volpe, 🐢 Tartaruga, 🐭 Topo, 🐶 Cane). Colori e sfondo dell'app cambiano con la
  tua community, come nell'app Zoo della serie.
- **Crea sticker con audio**: tab *Crea* → cerca l'audio su **MyInstants** (es. "airhorn",
  "bruh", "wow"), tocca ▶ per ascoltarlo, poi **Salva** e scegli la faccia (emoji) dello sticker.
- **Chat per ID**: ogni utente ha un ID tipo `ZOO-AB12CD`. Chiunque abbia il tuo ID può
  scriverti: apri *Nuova chat con un ID* e scrivi quello dell'amico (o mandagli il tuo dal
  Profilo → Condividi). Nella chat mandi messaggi di testo e **sticker con audio**: chi li
  riceve tocca lo sticker e sente il suono.
- **WhatsApp**: dal Profilo → *Aggiungi sticker a WhatsApp* mette i tuoi sticker (con l'emoji
  scelto) in un pacchetto che WhatsApp può importare. Nota: gli sticker WhatsApp sono solo
  immagini, quindi l'audio funziona nella chat dello Zoo; su WhatsApp va l'immagine.

## Come funziona la chat

La chat usa un broker **MQTT pubblico** (`broker.emqx.io`): nessun account, nessuna
registrazione. Ogni ID corrisponde a un topic privato `zoochat/v1/<ID>`. È una chat demo:
chi conosce l'ID ti può scrivere, quindi non mandare informazioni sensibili.

## Compilare l'APK

```bash
# serve JDK 17+ e Android SDK (piattaforma 34)
./gradlew assembleDebug
# APK in app/build/outputs/apk/debug/app-debug.apk
```

## Struttura

- `app/src/main/java/com/zoo/stickerchat/`
  - `Themes.kt`, `Pattern.kt` – community, colori e sfondi a simboli
  - `MyInstants.kt` – ricerca audio
  - `StickerStore.kt`, `StickerRenderer.kt` – sticker salvati e immagine sticker
  - `MqttChat.kt`, `ChatStore.kt` – chat via MQTT e archivio conversazioni
  - `WhatsAppStickerProvider.kt` – pacchetto sticker per WhatsApp (WAStickersAPI)
- `app/src/main/res/layout/` – schermate (onboarding, home con 3 tab, chat)
