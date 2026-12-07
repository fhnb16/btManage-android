# To do: Android

## 0.13.0: ten more makers (core 0.8.0)

New modules in the core, written from PairFree's notes (facts only) and checked only against the frames those notes give; **none tried on headphones here**. The settings section names their settings in both languages; an option with a number (minutes, dB, %, a numbered preset) is printed with it. To try, as for 0.12.0 (diagnostics "makers' protocols: …", log tag `vendor`):

- EarFun (Qualcomm models over GAIA, the others over EarFun's own frame; by exact name): levels, noise mode and ANC strength, ambient kind, game mode, two devices, microphone, tone volume, voice guidance, volume limit, auto off, spatial audio, balance, bass boost, ear detection; per-earbud taps on the Qualcomm models.
- 1MORE (46 models by name): handshake first, then levels and firmware, noise modes as each model has them, presets, connection mode, auto pause, two devices, spatial audio, sleep detection, voice control, double and triple tap, hold per earbud, sidetone, volume limit, vocal enhancement.
- SOUNDPEATS (GAIA; a setting appears only once the earbuds answer its read): noise mode and scenes, adaptive sound, game mode, two devices, LDAC, ear detection, touch and per-gesture actions, tone volume, auto off, the sound switches (dynamic EQ, bass, movie, spatial, surround, Dolby Atmos), adaptive volume, privacy mode, lights, volume limit, balance. Not the Capsule3 Pro, which speaks QCY's protocol.
- Sennheiser (GAIA v3; the CX models over Bluetooth LE, the others over the serial port): levels, firmware, noise mode, ANC kinds, transparency level, sidetone and the switches each model has (ear detection, auto pause, auto answer, comfort call, low latency, touch lock, eco mode, battery protection, voice guidance, two devices, tap sensitivity, aptX Lossless, bass boost, podcast mode).
- Dell (eight models) and Fairbuds 2: Airoha's RACE over the serial port. Levels, case, firmware, noise control; Dell's own noise control with transparency level, microphone and call noise reduction, busy light, voice guidance, boom answer, wear detection, auto off, sidetone; Fairbuds' wind and environment detection.
- Fairbuds XL (GAIA v1: battery in mV, preset, lights, voice guidance) and the first Fairbuds (Bluetooth LE: level, preset).
- Cambridge Audio Melomania (1+ and Touch over GAIA v1; the Connect models over GAIA v3): levels, presets, ambient, noise mode, auto off, spatial audio, loudness, sidetone, game mode, ear detection, mono, sleep mode.
- Moondrop (GAIA v3, vendor `001D`; the catalogue's Bluetooth names and any name with "Moondrop"; the serial profile, or GAIA's serial service when only that one is listed; the Space Travel 2 over Bluetooth LE): the earbuds list their features and only those are read. Levels per earbud and case, firmware, noise mode (ANC V2 and V3; the Audio Curation of the Space Travel 2 and Golden Ages 2), ANC strength, wind, touch V2, V3 or V4 per earbud and gesture, equalizer preset (by number), output gain of the Space Travel 2, and the switches (ear detection, spatial audio, head tracking, LED, two devices, dynamic bass, channel swap, knock, dual-mic ENC, auto sleep). The mode bytes are hardware reports of other projects, which disagree with how Moondrop's app names them.
- Baseus Bowie MH1 only (serial port; replies without a length, cut by size): level, firmware, noise mode with its scene, the three button slots, low latency, spatial audio, wind, bass boost, LDAC, sleep mode, volume limit, two devices. Other Baseus models use other envelopes.
- AirPods: the last two of PairFree's controls, which modes press and hold goes through (`1A`; at least two stay on, as LibrePods keeps them) and the press in a call (`24`).
- QCY: the levels of both earbuds and the case from the earbuds' broadcast (company `521C`), matched to the paired earbuds by the classic address inside it; the background scan now lets QCY's broadcasts through ("QCY" in the diagnostics' count of advertisements). With the LE address of that broadcast, the settings over QCY's GATT service `A001` (the link opens on that address, not the paired one): noise mode, scene, strength and transparency level, the older one-byte noise mode, balance, sound mode, tap sensitivity, prompt volume, and the switches (ear detection, game mode, touch lock, light, LDAC, two devices, dynamic EQ, wind, spatial audio, adaptive volume); each shown only once the earbuds answer it. Not the JieLi models, the key table or the equalizer. If the earbuds connect before a broadcast is heard, the link is tried again once one is (at most twice a minute).
- Jabra Elite 2 to 5 and Connect 5t (GAIA v3, vendor `0067`; serial port): the earbuds list their features, and only those are read. Levels per earbud and case, sound mode (off, noise cancellation, HearThrough) and which modes the button goes through (at least one stays), HearThrough on and its level, sidetone and its level, the button's action (voice assistant, Spotify, none), ear detection, auto answer, auto mute, auto pause.
- JBL protocol 4 (33 models by exact name: Live 680NC and 780NC, Live Beam, Buds and Flex 4, Tune 520BT2 to 785NC, Tune, Vibe and Wave Buds, Beam and Flex 3, Tour One M3, Endurance Peak 4 and others; the same Bluetooth LE service as the older JBL): host type written first, then everything read in one go. Levels (one for headphones), case, firmware, noise mode in each model's form (ambient sound control and the mode, or the mode alone), noise cancellation and Ambient Aware levels (only in their own mode), auto off, balance, spatial sound, sound effect, and the switches each model's page has (voice prompts, VoiceAware, SafeSound, low volume EQ, audio limiter, Hi-Res, speak to chat, adaptive noise cancellation, auto compensation, LE Audio, auto play and pause). Not the connection step of the Live Beam, Buds and Flex 4 (the checksum of the phone's name to another characteristic): if those three answer nothing, that step is the reason.
- JBL on Airoha's chips (19 models by exact name: Live Buds 3, Tour Pro 3, Live Free 2, Reflect Aero, Club Pro+, Reflect Mini NC, Live Free NC+, Quantum TWS and TWS Air, Quantum 910, 910P and 910X, Tune 670NC, 770NC, 775NC and 777NC, Endurance Race 2, Wave and Vibe Beam 2): Airoha's RACE over Airoha's serial service (secure), the Tune 670NC and 770NC over Airoha's Bluetooth LE service. The chip's name is read first, and noise, auto off and auto pause are written only once it is known, in that chip's form. Levels per earbud (which one answers is asked) and case, firmware, the model by its product id, noise mode, noise cancellation and Ambient Aware levels, auto off, auto pause, voice prompts (spoken or tones), VoiceAware, balance, SafeSound, spatial sound, sound effect, audio limiter, Hi-Res. PairFree had a Live Buds 3 answer these reads; the writes are tried nowhere.
- Sennheiser's older headphones. GAIA v2 (HD 250BT, 350BT, 450BT, 450SE, 458BT, CX 350BT, IE 80S BT over the serial port, secure; CX 400BT and Momentum True Wireless 1 and 2 over Bluetooth LE): level and charging, firmware, speech mode, sidetone, voice prompts, auto answer, smart pause, touch lock, transparent hearing, noise cancelling (off, on, adaptive), the IE 80S BT's button. Nautilus (Momentum 3, PXC 550, PXC 550-II; serial port, Sennheiser's own frame with a CRC-8): level (a percentage, or five steps on the PXCs), firmware, the Momentum 3's noise modes (off, airplane, outdoor, home; only while its switch is on) and pause with transparent hearing, the PXCs' noise cancelling and its strength, call enhancement and sound preset, smart pause, voice prompts. The Nautilus packets match the ones PairFree pins in its tests; none of these products answered anyone yet. Over Bluetooth LE the app's bonding steps are not run: if the earbuds are not bonded, the link fails.
- Skullcandy on Airoha's chips (28 models through Airoha's SDK: Dime Evo, Dime 360, Push ANC Active, Sesh ANC Active, Icon ANC, Aviator 900 ANC, Hesh 360 and 540 ANC, Crusher 720, 900 ANC, PLYR, SLYR Pro and others; Airoha's serial port): levels, firmware, the noise modes in the form of the chip read first (none on the AB155x) with the filter and mode bytes the app picks for each product, adaptive noise cancelling, game mode, two devices, sidetone, voice prompts, the Crusher's bass. Recognised by the product's name; a longer name, and the models that share a name with Skullcandy's Qualcomm ones, only when Airoha's service is listed. The catalogue gives product names, not Bluetooth names: a name the earbuds broadcast differently is not recognised.
- QCY's models on JieLi's chips (95 vendor ids, the ones with `0x70` in bits 4 to 7): JieLi's RCSP over Bluetooth LE (service `A002`), found by the same broadcast. QCY's items travel inside RCSP's custom command, so they get the same settings as the other QCY models; the older ones keep game mode, sleep mode and the battery among JieLi's attributes and give the firmware in the target info, the newer ones (`0x8070`) give battery and firmware as items; in-ear detection and balance are attributes on all. The DT10, T13 ANC and T13 ANC2 take their noise mode as JieLi's attribute 11, and the first two their strength. Neither PairFree nor we have seen one answer.
- Baseus beyond the Bowie MH1 (132 models from Baseus' app 2.18.0): 31 over the serial port as the MH1, 25 over the serial port in Baseus' `78 9C` frame with a CRC, 76 over Bluetooth LE in one of the two layouts of Baseus' public configuration. Levels (each earbud and the case, or the headphones'), firmware, noise control with each model's scenes and its strength of one's own (some only on newer firmware), spatial sound, balance, dynamic sound and its bass, the volume limit, and the switches each model's screens have (low latency, wear detection, two devices, LDAC, rapid mode, desktop mode, longer battery, sleep helper, finding left and right). Not built: the six models whose layout the app finds by discovery (Eli Sport 1, EX, Bowie 35 Max, P1, WX5 Pro, Storm 5), the equalizer, the gestures but the MH1's, the lamps, the Sleep SK1 speaker.
- Custom equalizer bands (a slider per band, keys `eq_hz_<hz>` shown as "1 kHz", or `eq_band_<n>` where the frequency is unknown): Sony (the user's curve of 6 or 10 bands), Bose (tone control: bass, middle, treble and the two between), Nothing (the simple three-band curve), 1MORE (13 models), OnePlus and OPPO (the equalizers the earbuds keep, capability bit 34: choose one, change its bands; adding one is left to HeyMelody), Huawei (the custom slot in use on 11 models, in whole decibels), Jabra on GNP (every band within its own maximum; the master gain, frequencies and Q kept), Jabra on GAIA (the seven Elite and Connect models: each band's maximum from Jabra's feature 7, the bands through Qualcomm's music plugin `001D`, the whole range written in 1/60 dB), Soundcore (32 models whose equalizer is written in the plain `02 81` or the corrected `02 83` packet: the eight bands of 100 Hz to 12.8 kHz in whole dB from -6 to 6, read from the state, written as the custom curve `FE FE` to both earbuds, the correction as OpenSCQ30 computes it; checked against OpenSCQ30's example packets; the model's presets by name, from the same table, which choose the curve the earbuds keep), Samsung (the nine-band custom curve of the Buds3 and Buds4 families, in steps of -10 to 10 whose size in dB is unknown; written only, so the bands show what was written in this connection, and the earbuds forget it when they turn off), Baseus (56 models over the serial port: the eight-band curve, id 101; the earbuds do not report it, so the bands appear only once they confirm a write; "Custom" writes a flat curve first). Not on a device.
- Skullcandy on Airoha, added: the strength of noise cancelling and transparency (the live gain only; the app also saves it in the SDK's NV key, left out, so the earbuds may forget it when they restart), the sidetone level, wear detection. Not on a device.
- Still not built: Audio-Technica (PairFree has only the commands, not the answers); Skullcandy's other stacks (Qualcomm, Bragi, Bluetooth LE), and on Airoha its buttons and equalizer (the custom curve needs a port of Airoha's filter coefficients; the presets need the PEQ subset read); custom bands and presets of the Soundcore models with HearID or a packet of their own (about 25), SOUNDPEATS (the curve rests on each model's "classic" curve from SOUNDPEATS' server), Cambridge (the read and the frequencies are not known), EarFun, SOUNDPEATS, Sennheiser, Pixel, Dell; the six Baseus models known only from discovery (Eli Sport 1, EX, Bowie 35 Max, P1, WX5 Pro, Storm 5: their GATT layout is unknown) and Baseus' presets (coefficients from Baseus' server).
- Fixed: lint's `WrongConstant` in `GattPipe.kt` (the status of `writeCharacteristic` and `writeDescriptor` on Android 13 and later is a `BluetoothStatusCodes`; the value is the same 0).

## 0.12.0: makers' own protocols (core 0.7.0)

Every maker's protocol now lives in the core (`btManage-core/crates/btmanage-core/src/vendor/`); this application only opens the link the core names and carries bytes (`service/VendorLink.kt`, `service/GattPipe.kt`). The facts come from PairFree's notes and the projects each module names (GPL sources: facts only, no code). Every module is checked against recorded or published frames in the core's tests; **none has been tried on headphones here**. Switched off with "Talk to headphones directly" in the settings. To try, with the diagnostics text ("makers' protocols: …") and the detailed log (tag `vendor`):

- AirPods and Beats: AAP through the core, levels and noise control as before; the settings of AAP that the core offers (ear detection, press speed and the rest) on the device page.
- Sony (WH and WF, both tables), Samsung Galaxy Buds (2019 to Buds3), Nothing and CMF, Soundcore (83 models), Pixel Buds (Pro, Pro 2, 2a, 2020, A-Series): serial port. Does the link open ("ready" in the diagnostics), and do levels and the settings section appear?
- Huawei and Honor (FreeBuds, FreeClip, FreeLace, FreeArc, Eyewear; 52 models by name, others by family name): serial port, secure. Noise mode with strength, ear detection, low latency, two devices, quality, case tones, keyed settings (spatial audio, ear tips…), sound presets, double and triple taps.
- OnePlus and OPPO (85 models from HeyMelody's catalogue; the earbuds' product id names the model): serial service `079A`. Noise mode with sub-modes as the catalogue gives them, presets, the shared switches (game mode, two devices, bass engine…).
- Bose (BMAP, serial): listening modes by the names the headphones give, the QC35's noise mode, noise cancelling level where there are no modes, two devices, sidetone, spatial audio and the switches. The BMAP-only earbuds open the service on channel 8.
- JBL (58 models of the Harman families, by exact name): **Bluetooth LE**, the first maker on the new GATT link, opened on the classic address with the LE transport (JblTray saw the Tune Flex 2 answer there). The Quantum 360 range over the serial port. Noise control (`91`, or `31`/`32` on the older), auto play and pause. If the LE link never opens, a scan for the LE side's own address is the next step (not built).
- Jabra (GNP models; not Elite 2, 3, 4, 5 or Connect 5t, which speak GAIA): serial port, channel 3 as the fallback. Noise mode, HearThrough and ANC strength.
- Not built: QCY (Bluetooth LE found by a scan only), JBL's protocol 4 and Airoha models, Jabra's GAIA models, Sennheiser, EarFun, 1MORE, SOUNDPEATS, Audio-Technica, Skullcandy, Cambridge, Moondrop, Baseus, Dell, Fairbuds. Custom equalizers and touch controls are left out for every maker but Huawei's taps.

## 0.11.2: after a log from Android 8.1 (rockchip px30_evb), core 0.6.1

What the log showed: no hands-free profile service on that unit (`profile services: 2, 4`), so Android itself has no level; AAP refused at once (old stack); AirPods 4 ANC, fully charged, came out as one earbud at 40 %, read from message `07 19 07…`, which they send from their own address as they connect. AirPods 2 sent only the pairing-mode message `07 0F 00…`. Built, not run on a device. To try:

- The core reads levels only from the status broadcast, prefix `01` (as CAPod does). The wrong 40 % is gone; the diagnostics count the status broadcasts ("status broadcasts (07 19 01)"). If that count stays 0 with the AirPods out of the case and the lid open, the pair does not broadcast its levels to that phone at all.
- The background scan wakes the phone only for `07 19 01`.
- The diagnostics list each device that has levels: its name, paired or not, each level with its source and age.
- "Use for sound" is not shown before Android 9, where one audio device plays at a time and there is no `setActiveDevice`.
- Android's record is not read before Android 10 (no `getMetadata`): no helper through Shizuku every few passes for nothing.
- A wrong level remembered before 0.11.2 stays, dimmed, until it ages out or the device is forgotten.
- Not done: the true levels, in steps of 1 %, are in the encrypted last 16 bytes of the status broadcast (AES-128, key `ENC_KEY` that the pair hands over AAP, request `04 00 04 00 30 00 05 00`; LibrePods and CAPod use it). It needs one working AAP channel to fetch the key.

## 0.11.0: after PairFree; battery use

Written after reading PairFree (GPL-3.0, so its code is not taken; only what it says about the protocol), which has seen levels over AAP on AirPods Pro 2, Pro 3 and Max 2. Built, not run on a device. To try:

- AAP: the second round of the opening now goes 5 s after the first, as in PairFree, not right behind it. On the Pixel 7 Pro: do levels (code `04`) come now? The detailed log shows the packets sent (`aap ->`) as well as those received.
- The diagnostics give `Build.ID` and whether the phone's stack is known to be fixed (PairFree's rule: Android 17; Pixel on 16 with a build starting `CP1A`; OnePlus, OPPO, realme on 16). Samsung on Android 16 is not on that list: there AAP is expected to fail and only advertisements are left.
- The model number and firmware from AAP packet `1D` on the device page and in the diagnostics ("accessory info"). The strings are recognised by their form (`A3048`, `7A305`), as their order is not confirmed.
- "Use for sound" on a connected audio device: `BluetoothAdapter.setActiveDevice`, then `setActiveDevice` on each profile service, then the helper through Shizuku or root. Whether shell is let through is not known.
- Battery use, after a report from a Samsung phone that the application drains the battery:
  - in the background the scan stops while nothing that broadcasts its levels (an Apple accessory, an audio device) is connected;
  - in the background it takes only Apple message `07` and Fast Pair, matched in the Bluetooth chip, no longer every message of every iPhone around. If levels from advertisements now come only with the application on screen, an AirPods block that does not start with `07` is why;
  - with the application off screen and nothing connected, a pass every 30 s instead of 5 s.
- 0.11.1: with the application off screen the service makes its first pass at once after a start (after a reboot, too), not 25 s later; lint warnings cleared (unused strings and animations, a manifest that let televisions without Wi-Fi or GPS install it); Gradle 9.9.3, AGP 9.5.3, Kotlin 2.5.0, Compose BOM 2026.12.00, compiled against Android 37.2. No compiler warnings. To try:
  - every text field (the console, sharing by address, the pairing code): typing, and text the application puts in, such as a template in the console. `AppTextField` now keeps its text in a `TextFieldState`, which the new Compose asks for;
  - the device list in the Material You design, which moved to the new `ListItem`.
- Left on purpose: hiddenapibypass 6.x, a new major version under the AAP channel, not to be changed before the channel is seen working on a phone.
- Still open on that Samsung: AirPods levels did not show after 0.10.2 either. The diagnostics text from that phone, AirPods connected and in the ears, the application on screen for a minute, is what tells why.

## First: AirPods levels over the accessory protocol

0.4.0 on a Pixel 7 Pro with Android 16: the channel opens, noise control works, 34 packets arrived, and none of them gave a level. 0.4.1 opens the conversation as the LibrePods application does (feature flags `D7`, every notification asked for, all of it twice), where 0.4.0 followed the LibrePods description. If the levels still do not come, the diagnostics now list the packets by operation code with the last of each: the battery packet is code `04`, 22 bytes for a pair of earbuds and a case.

Advertisements on the same phone: thousands of Apple messages of other types arrived, not one of type `07`, the one with the levels. Why the phone does not hear them, while a Windows computer does, is not known.

## Earlier: AirPods show no levels

Open since the first run, through 0.2.0 and 0.3.0, on the maintainer's phone, while the Windows application shows the same AirPods fine. The cause is not known: read as code, the path from the scan to the core is the one Windows uses. Ruled out: the `neverForLocation` flag (CAPod, OpenPods and LibrePods declare the scan the same way).

What 0.4.0 changed about it, none of it confirmed: the message is taken from the raw advertising packet; the scan listens all the time while the application is on screen; a pairing is matched without its name, by the service Apple's accessories offer; a model the core's table does not list still matches; the earbuds the user has connected are taken in at any signal strength.

What settles it is the text under Settings, About, Diagnostics, copied with the AirPods connected and in the ears and the application on screen for a minute. It tells the cases apart:

- "advertisements: 0 total": Android delivers nothing to the scan.
- Advertisements arrive, but "Apple message types" has no `07`: the AirPods do not broadcast, or Android does not pass that message on.
- `07` is there, "list: … 0 from advertisements": the core turns the message down; "last message with levels" shows its first bytes.
- Levels from advertisements are there, but not on the AirPods: the matching; the line of the pairing says how it was marked ("Apple: name", "product", "service" or "no").

## 0.10.0: the widget's panel, the share menu, watches, the console, TV

Written without a compiler. To try:

- The widget's panel, laid out as the Windows tray panel: the headphones on top with an outline, the level and the meter for each bud and the case, the bolt while charging; noise control under them as a row of four; the other active devices with their glyph and level; "All devices", a new device and the settings at the bottom. All four designs, light and dark.
- The widget: a button with the noise mode under headphones that have noise control; a tap moves to the next mode.
- btManage in Android's share menu: one file, several files, text from a browser. Paired btManage first, a tap sends and the panel closes after the files are copied; a device not paired asks for its code; "A browser" offers the files on the page of 0.9.0 and shows its address.
- A Mi Band or Amazfit band connected through Zepp or Mi Fitness: its level and charging, from its own battery characteristic. Watches and bands that offer the standard Battery Service the same way. Wear OS and Galaxy watches give nothing yet (see Devices and data).
- The console: "About the device" (type, class, profiles, services from SDP, the level Android keeps), "Read all" after connecting over GATT, names of the standard services and characteristics, values read as text, percent, PnP ID and so on, read and subscribe from each row of the list.
- Android TV: only the chosen tab exists, so the arrows of the remote no longer slip into the next tab. AirPods: the accessory channel is now tried for AirPods known by their name or model as well, since a TV often keeps no list of services for them; whether it opens depends on the TV's Bluetooth stack, which the diagnostics text tells ("AAP: …").

## 0.9.0: a page for browsers

Written without a compiler. Share, Browser: switched on, the screen shows `http://<phone>:8080/<key>`. To try from an iPhone and a Mac on the same Wi-Fi: the page opens in Safari in light and dark; files offered on the phone download with their names (Cyrillic ones included); several files picked at once upload one after another with their progress, and land in the history of the Share screen, where Open and Pass on work; text arrives and copies; an address without the key gets "Not found". A file of a few gigabytes both ways. The server stops with the process; whether Android keeps it alive with the screen off, while the device service runs, is not known.

## 0.8.0: pairing for sharing, device tools, tidier screens

Written without a compiler. To try:

- Sharing now takes items only from paired devices. The code shows under Share; "Pair" on another device asks for it; after that both send to each other, also after a restart. A wrong code five times makes a new one.
- The Share screen: each device heard with its actions in its row, text in a dialog, the history with copy, open and pass on.
- A device page: send a file or text over Bluetooth (Android's own sharing asks for the device); "Find" with the distance from the signal and closer / further; "Play a sound" on Fast Pair earbuds, through the Fast Pair message stream, which Google's service may already hold.
- Choices with many or long options are a drop-down in Material You now: the device and the way in the console, which showed as unnamed cells before.
- The console in three sections: where to, the command, the exchange.

Not possible here, and why: a sound from AirPods comes through Find My, which Apple keeps to its own devices. Each bud's own distance: AirPods and most earbuds broadcast from one bud at a time.

## 0.7.0: sharing

Written without a compiler. To try: two phones, or a phone and a computer, on one Wi-Fi network; each finds the other within a few seconds; text and a file of a few hundred megabytes go both ways; with taking off, the sender is told no; with the application closed and taking on, an item still comes in and a notification says so; a typed address works where the devices do not find each other. On a network that keeps devices apart nothing goes through, and the screen says so.

The retry of an update that failed, in the banner and under Settings, About.

## 0.6.0: tools

Written without a compiler and without a phone at hand. To try:

- Strangers' earbuds stay out of the list, and switch on under Settings, General, Device list. With the core 0.3.4, the user's own AirPods take levels from advertisements only while connected to the phone.
- Hide a device, show the hidden ones again.
- Remove a device: refused as an ordinary app from Android 13, done through Shizuku or root (`unpair` in `elevated/Helper.kt`).
- The detailed log: switched on, a few minutes with the AirPods, shared to a messenger. The file holds the diagnostics text, then the log lines.
- The console: GATT on a Bluetooth LE device (connect, the list of characteristics, read the battery, subscribe), RFCOMM on a serial module (SPP and AT), the +ANDROID code to a headset, raw AAP to AirPods.
- Send a file: Android's Bluetooth sharing opens with the file; the receiving phone gets it as from any other phone.
- The Battery Service read on dual-mode devices that do not list it.

Not done yet, and why:

- Sharing between two btManage, over Bluetooth and over the local network, on all three systems: one protocol for all of them, planned in the core's TODO. Receiving files over Bluetooth Object Push stays with Android, which does it already.
- Batteries behind makers' own commands over a serial line (Lovense's `Battery;` and the like): the console sends them by hand; reading them on their own needs the protocol of each maker in the core.
- AT commands to a headset beyond `+ANDROID`: Android sends no other result code from an application. With root, the hands-free channel itself could be opened; not attempted.

## Android TV (0.5.0)

Written without a TV at hand. To try on one:

- The tile in the row of applications (`drawable/tv_banner.xml`), and that the application starts from it.
- The remote alone: from the start, the first press of an arrow lands somewhere sensible; every control of every screen and settings tab is reached and shows the highlight (`Modifier.focusRing`) in all four designs; Back leaves a device page and closes the dialog of a new device.
- The two tabs: the arrows between Devices and Settings, and that the pages do not slide over each other while the focus moves.
- Lists scroll along with the highlight.
- The margins at the edges of the picture, and the width of the content.
- The Bluetooth permissions and the foreground service on a TV, and what Android TV allows in the background.

## Then: build and run 0.4.0

Versions 0.3.0 and 0.4.0 were written without a compiler and without a phone at hand. In this order:

- It compiles, the core included: `btm_hub_cell` and its JNI twin `hubCell` are new in core 0.3.0, and the Android application will not link against an older core.
- A connected headset shows its level. If not, the diagnostics text tells which source stayed silent: whether `isConnected` and `getBatteryLevel` answer, which profile services Android handed over.
- Adding a device: the search finds a headset in pairing mode and a Bluetooth LE mouse, a tap brings up Android's pairing dialog, the device lands in the list. On Android 11 and earlier with Location off, the note about it shows.
- The panel a tap on the widget opens: half the screen, the home screen dimmed and blurred behind it, closes on a tap beside it and on Back, both buttons, the search inside it, in all four designs.
- The swipe between Devices and Settings, and that it does not fight the scrolling row of tabs inside Settings.
- Android's record of a device through Shizuku: levels of each earbud for Fast Pair earbuds, maker, model, firmware. "Android's record" in the diagnostics says how the read went. It rests on the shell user being allowed to read it, which only a run confirms.
- Connect and disconnect: as an ordinary application (expected to be refused from Android 12), through Shizuku, with root. The helper (`elevated/Helper.kt`) rests on assumptions about `app_process` that only a run can confirm: that the Bluetooth module can be reached there, and that the shell user is allowed to connect a device.
- The codec: read directly up to Android 12, from `dumpsys bluetooth_manager` with Shizuku or root later. The parser was written from memory of that output.
- The GATT battery read on a Bluetooth LE mouse or keyboard, and that it leaves the device's own link alone.
- All four designs in light and dark, with the system accent and with Bluetooth blue: every screen and every settings tab. The controls of Fluent, Holo and Android 2.1 are drawn from memory and were never seen on a screen: sizes, colours and proportions need a look and a correction pass.
- The status bar icons following the theme of the application.

Still open from before:

- Notifications: the ongoing one, a headphone connecting, a low battery.
- The updater end to end: the "install unknown apps" screen, the download with its progress, Android's confirmation, the notification when the application is in the background, the silent update on Android 12 and later, the service coming back after the update.
- The widget in every layout, detail level, background and theme, in light and dark, at several sizes, in every design.
- The service starting with the phone.
- A signed release installing over an earlier one.

## Devices and data

- AAP for AirPods (`service/Aap.kt`, the packets in the core) is written: exact levels, noise control, conversation awareness. To try: that the channel opens on a phone with a fixed Bluetooth stack (Pixel on Android 16 QPR3 or later, recent OnePlus, OPPO, realme), that the levels of left and right are not swapped (the LibrePods description contradicts itself there), that the mode follows the AirPods when it is changed on the buds themselves, and what the section says on a phone where the channel fails. Ear detection is not read yet: the description names the buds primary and secondary, not left and right.
- Noise control from the panel the widget opens. It shows the mode, not a switch for it, because four choices do not fit in a row at half the screen.
- Makers' own protocols on a serial channel, for the levels of each earbud where Fast Pair does not give them: Samsung Galaxy Buds, Huawei FreeBuds, Sony, Nothing, Soundcore, Xiaomi. Each needs a parser in the core, written from the public descriptions (GalaxyBudsClient, OpenFreebuds, OpenSCQ30 and the like), an RFCOMM transport here, and a pair of the earbuds to try it on: the layouts differ from model to model.
- The Fast Pair message stream (RFCOMM, one protocol for every Fast Pair device: levels, model, ringing a lost earbud). Google's own service usually holds that channel, so it is worth trying only where Google's service is absent.
- Match the levels in Fast Pair advertisements to the paired device. Today they are listed as a device of their own.
- More of what the Apple message says: lid open or shut, the colour, which earbud holds the microphone.
- The Device Information Service of Bluetooth LE devices (maker, model, firmware), read along with the Battery Service.
- Wear OS watches (Pixel Watch, Galaxy Watch 4 and later): their level reaches a phone application only through Google's Wear OS data layer, which needs a small application of ours on the watch and the Play services library here. Samsung's older watches go through Galaxy Wearable's own interface. Newer Xiaomi bands (Smart Band 8 and later) encrypt their protocol after a pairing their own application makes.
- Battery of game controllers that report it only in a HID report. Android gives applications `InputDevice.getBatteryState` from Android 12; not used yet.
- Tell the vendor of a paired device, to stop relying on names. Android keeps the product identifier from applications.
- Do the codec read for the privileged path without `dumpsys`, whose format is not a contract.
- In the search for a new device, say what kind of device each one is.

## Widget

- A configuration screen per widget instance, so two widgets can differ. Today one configuration serves them all.
- A resizable layout that drops detail as the widget shrinks.
- A refresh button, and a tap on a device opening its page.
- Outlines of the earbuds and the case, as on Windows.
- Connect and disconnect from the widget.

## Application

- Icons for the kinds of device in the lists.
- Language choice inside the application. Android 13 and later offer it in the system settings already.
- A tile in Quick Settings.
- Material You: a navigation bar at the bottom in place of the two top tabs, and a layout for tablets and foldables.
- The dialogs and menus of the historical designs. The list a spinner opens is still the Material menu in the design's colours.
- Shrink the release with R8, keeping `btmanage.core.Native` and `elevated.Helper`.
- Tests: the JSON mapping in `Devices`, the notification rules in `DeviceService`, `parseCodecs`.

## Distribution

- Google Play and F-Droid. The use of Shizuku, root and calls outside the public interface needs a second look against Google Play's rules.
- A release without the debug fallback: fail the build when the signing secrets are missing on a tag.

## Beyond Bluetooth devices

- AirPlay sender and receiver.
- AirDrop.
- Clipboard and notification sync with the desktop clients.
