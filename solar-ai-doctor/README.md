# Solar AI Doctor — Prototype 0.1.0

Standalone Android prototype for solar-system service technicians.

## Current prototype
- Arabic Android interface.
- Camera capture using the device camera app.
- On-device OCR (Google ML Kit) to read visible inverter display text.
- Basic extraction of common-looking fault-code patterns.
- Manufacturer/model/code input.
- Safety notice and explicit no-guess behavior when a verified code mapping is unavailable.

## Planned next stages
1. Verified manufacturer/model fault-code library with source manuals.
2. Solar panels, strings, MPPT, batteries/BMS, protection and wiring diagnostic workflows.
3. Cloud diagnosis API and authenticated updates.
4. Image datasets and trained models for visual board/component inspection.

## Build
The GitHub Actions workflow at `.github/workflows/solar-ai-doctor-apk.yml` builds a debug APK and uploads it as an artifact.

This prototype does not yet provide AI visual fault diagnosis or a complete fault-code database. OCR reads visible text only. Electrical testing and qualified technician review remain necessary.
