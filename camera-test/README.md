# Camera overlay test apps

Throwaway head unit tests (Atoto A5L, Android 9): can a box be drawn over the stock back-up camera,
and does an app hear the reverse signal? `build.sh` writes both APKs to `dist/`. The system one is
signed with Android's public platform key, fetched at build time and not stored here.
