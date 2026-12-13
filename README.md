# RedeControl

Scanner de rede local (Android) + ações nos aparelhos que expõem serviço controlável.
App independente — não mexe no ScannerCam.

## O que faz
- Varre a sub-rede /24 (ping sweep paralelo)
- Identifica cada aparelho: IP, hostname, MAC, fabricante (OUI), portas abertas
- **mDNS (NsdManager):** descobre nomes de serviço (_http, _rtsp, _ipp/_printer, _googlecast, _ssh, _workstation)
- **Alerta de aparelho novo:** marca com "● NOVO" todo dispositivo nunca visto antes e mostra um aviso no topo
- Adivinha o tipo (câmera, Android, PC, IoT/ESP32, impressora)
- Ações por aparelho:
  - Abrir web (80/8080/443)
  - Ver câmera (RTSP 554) num player externo
  - Dica ADB (porta 5555 — seus celulares com depuração Wi-Fi)
  - Ligar PC via Wake-on-LAN (magic packet)
  - Copiar IP
- Botão de refresh no topo zera a lista de "conhecidos" (tudo volta a contar como novo)

## Como gerar o APK
1. Abra a pasta no Android Studio (ele baixa o Gradle wrapper sozinho).
2. Deixe sincronizar as dependências.
3. Build > Build APK(s)  (ou  ./gradlew assembleDebug  depois que o wrapper existir).
4. APK em: app/build/outputs/apk/debug/app-debug.apk

## Estrutura
- NetworkScanner.kt — motor de varredura (ping, portas, ARP)
- MdnsDiscovery.kt — descoberta de serviços por mDNS
- KnownDevicesStore.kt — persiste aparelhos vistos (detecta novos)
- DeviceActions.kt — ações (web, RTSP, WoL, ADB, copiar)
- Device.kt — modelo + regra de tipo
- OuiLookup.kt — fabricante pelo MAC
- ScanViewModel.kt / MainActivity.kt — estado e UI (Compose)

## Próximos passos
- ARP ativo via socket (contorna restrição do /proc/net/arp no Android 10+)
- Notificação do sistema quando aparece aparelho novo (Android 13+ pede POST_NOTIFICATIONS)
- Base OUI completa do IEEE
