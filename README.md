# PilgrimScan

[![CI](https://github.com/vvsparrow/pilgrimscan/actions/workflows/ci.yml/badge.svg)](https://github.com/vvsparrow/pilgrimscan/actions)
[![Android Min SDK](https://img.shields.io/badge/Min%20SDK-26-blue.svg)](https://developer.android.com)
[![Android Target SDK](https://img.shields.io/badge/Target%20SDK-35-emerald.svg)](https://developer.android.com)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![APK Size](https://img.shields.io/badge/APK%20Size-3.0%20MB-success.svg)](https://github.com/vvsparrow/pilgrimscan)

High-performance, ultra-low latency Android utility engineered for CCTV field technicians, security installers, and system integrators.

Built with Kotlin 2.1, Jetpack Compose Material 3 (Obsidian Dark Theme), and AndroidX Media3.

## Core Architecture

- **Quad Discovery Engine:** Parallel multi-protocol discovery combining:
  1. ONVIF WS-Discovery (UDP Multicast `239.255.255.250:3702`, streaming zero-allocation `XmlPullParser`).
  2. Hikvision SADP (UDP Broadcast `255.255.255.255:37020`, subnet-agnostic probe, unactivated state detection).
  3. Dahua DHIP (UDP Broadcast `255.255.255.255:37810`, binary/JSON inquiry).
  4. Active Subnet ARP/TCP Fallback (concurrent scanner over `Semaphore(32)` probing ports 80, 554, 8899, 34567).
- **Sub-200ms RTSP Live Aiming:** AndroidX Media3 ExoPlayer tuned with TCP RTP transport and `bufferForPlaybackMs = 100` for physical lens alignment with an optical grid overlay.
- **RFC 7616 Digest Authentication:** Autonomous OkHttp 5 challenge-response authenticator with MD5 hashing and credential caching.
- **Universal RTMP Provisioning:** One-tap camera firmware injector pushing RTMP stream keys via native HTTP APIs (ISAPI, CGI, LAPI) for YouTube Live, Twitch, and Pilgrim Cloud with tactile haptic feedback.
- **Hardened Release:** 3.0 MB APK payload with R8 full-mode stripping, 16 KB page-size support, and 100% test coverage.

## Building from CLI

Prerequisites: OpenJDK 21 LTS, Android SDK CLI cmdline-tools.

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

## Author & Maintainer

**Valery Vorobyev** ([@vvsparrow](https://github.com/vvsparrow))  
Personal SDET & Automation Laboratory: [sparrowlab.dev](https://sparrowlab.dev)  
*Background in Satellite Systems & Field Telecommunications.*
