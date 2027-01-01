# Outfit app

Suggests an outfit from my own wardrobe, based on today's weather in Chester, and says why.

Status: all five build stages are in place. Next: using it every morning and changing what annoys me.

## Run it

Needs Java 21.

- Run the tests: `.\mvnw.cmd test`
- Start the app: `.\mvnw.cmd spring-boot:run`, then open http://localhost:8080

To use it on a phone, connect the phone to the same Wi-Fi as the computer and open
`http://<computer's IP address>:8080`. The app has no login, so only run it on a network you trust.

The wardrobe is saved in `data/` and photos in `photos/`. Git ignores both, so back them up yourself.

## How it chooses

Every outfit has a top, a bottom and shoes. A mid layer and outerwear are optional.

It never uses anything in the wash, or a colour pair marked as a clash. If the chance of rain reaches 50% in any
hour I am out, the outerwear must be waterproof. If nothing waterproof can be worn, it says so.

The rest are scored, and the highest score wins:

- Lose 2 points for each warmth point away from the target. The top, mid layer and outerwear count.
- Lose 3 points for each top, mid layer or bottom worn in the last two days.
- Gain 1 point for each top or outerwear in a colour that suits me.

| Coldest it feels while I am out | Warmth target |
| --- | --- |
| 18°C or more | 2 |
| 12°C to below 18°C | 4 |
| 6°C to below 12°C | 6 |
| Below 6°C | 8 |

## Built with

Java 21, Spring Boot, H2, and plain HTML, CSS and JavaScript. GitHub Actions runs every test before a change can be merged.

Weather data by [Open-Meteo.com](https://open-meteo.com/).
