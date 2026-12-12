# FunnyGuilds 6.x

[English](README.md) · [Dokumentacja FunnyGuilds](https://funnyguilds.dzikoysk.net/) · [Discord](https://discord.gg/CYvyq3u)

FunnyGuilds 6.x to nowa wersja pluginu w trakcie rozwoju. Profile graczy powstają przy wejściu na serwer. Gildie, role, zaproszenia i tereny są zapisywane w bazie SQLite w pliku `plugins/FunnyGuilds/funnyguilds.db`. Ta wersja tworzy nową bazę SQLite. Nie zmienia plików H2 z wcześniejszych wersji 6.x ani nie importuje z nich danych.

## Polecenia gildii

- `/zaloz <nazwa>` tworzy gildię. `/info [nazwa]` pokazuje jej członków i role.
- Liderzy i zastępcy mogą użyć `/zapros <gracz>`, aby zaprosić gracza lub wycofać zaproszenie. Polecenie `/dolacz [nazwa]` wyświetla lub akceptuje zaproszenia, a `/opusc` pozwala opuścić gildię.
- Liderzy i zastępcy usuwają członków poleceniem `/wyrzuc <gracz>`. Lider może też usuwać zastępców, zmieniać rolę zastępcy poleceniem `/zastepca <gracz>`, przekazać przywództwo poleceniem `/lider <gracz>` lub rozwiązać gildię poleceniem `/usun confirm`.
- Polecenia mają domyślnie nadane uprawnienia `funnyguilds.commands.<angielska-nazwa>`, np. `funnyguilds.commands.create` dla `/zaloz` i `funnyguilds.commands.kick` dla `/wyrzuc`. O dostępie do akcji decyduje też rola w gildii.

Aby włączyć tereny, ustaw `enabled: true` w pliku `plugins/FunnyGuilds/regions.yml` i uruchom ponownie serwer. Nowa gildia zajmuje kwadrat wokół założyciela o domyślnym promieniu 50 bloków. Tereny nie mogą na siebie nachodzić. Ochrona obejmuje bloki bezpośrednio stawiane i niszczone przez graczy. Na terenie gildii mogą to robić tylko jej członkowie.

## Praca nad pluginem

Użyj Javy 25 i Minecrafta 26.3 na silniku Paper. Serwer deweloperski i API korzystają z kompilacji Paper nr 270.

- Uruchom `./gradlew build`, aby zbudować plugin i wykonać testy integracyjne.
- Uruchom `./gradlew :funnyguilds-targets:spigot-server:core:runServer`, aby włączyć serwer deweloperski.
- Użyj nowego katalogu serwera dla wersji 6.x. Opublikowane wydania znajdziesz na [stronie pobierania](https://funnyguilds.dzikoysk.net/download/).
