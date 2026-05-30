Android Voice Client - local MVP

This Android client sends spoken warehouse items to the desktop app local API.

Desktop API endpoints:
- GET /api/health
- POST /api/voice-items
- GET /api/voice-items/pending
- POST /api/voice-items/approve
- POST /api/voice-items/reject

Default port: 8090 (fallback ports are tried automatically).

Usage:
1. Put desktop PC IP address in app, e.g. http://192.168.1.20:8090
2. Start speech recognition
3. Edit recognized text if needed
4. Choose movement (KI/BE), quantity and unit
5. Send

