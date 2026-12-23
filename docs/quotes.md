# Фразы при выходе из фокуса

Одна из них звучит, когда рабочую сессию заканчивают раньше времени. Тексты лежат в `ui/Quotes.kt`, записи — в `res/raw/`.

Каждая фраза сверена с текстом произведения, а не со сборником афоризмов. Русский текст — вольный и местами сокращённый перевод, сделанный для приложения, поэтому дословной цитатой его не считай. Почти дословно приведён только Толстой.

| Автор | Откуда | Оригинал или перевод, с которого сделан текст | Источник |
|---|---|---|---|
| Кэнко-хоси | «Записки от скуки», 92 | 初心の人、二つの矢を持つ事なかれ。後の矢を頼みて、始めの矢に等閑の心あり。毎度、たゞ、得失なく、この一矢に定むべしと思へ | [tsurezuregusa.com](https://tsurezuregusa.com/092dan/) |
| Кэнко-хоси | «Записки от скуки», 188 | 一事を必ず成さんと思はば、他の事の破るゝをも傷むべからず […] 万事に換へずしては、一の大事成るべからず | [tsurezuregusa.com](https://tsurezuregusa.com/188dan/) |
| Уильям Джеймс | «Принципы психологии», 1890 | The faculty of voluntarily bringing back a wandering attention, over and over again, is the very root of judgment, character, and will | [Project Gutenberg](https://www.gutenberg.org/ebooks/57628) |
| Эпиктет | «Беседы», «О внимании» | When you have remitted your attention for a short time, do not imagine this, that you will recover it when you choose […] a habit of not attending is formed in you; then a habit of deferring your attention | [Project Gutenberg](https://www.gutenberg.org/ebooks/10661), английский перевод |
| Сенека | Письма к Луцилию, 1 | Omnes horas complectere; sic fiet ut minus ex crastino pendeas, si hodierno manum inieceris. Dum differtur vita transcurrit | [The Latin Library](https://www.thelatinlibrary.com/sen/seneca.ep1.shtml) |
| Сенека | «О скоротечности жизни», 1 | Non exiguum temporis habemus, sed multum perdidimus. Satis longa vita et in maximarum rerum consummationem large data est, si tota bene collocaretur | [The Latin Library](https://www.thelatinlibrary.com/sen/sen.brevita.shtml) |
| Марк Аврелий | «Наедине с собой», II, 5 | Every moment think steadily […] to do what thou hast in hand with perfect and simple dignity […] and to give thyself relief from all other thoughts. And thou wilt give thyself relief if thou doest every act of thy life as if it were the last | [Project Gutenberg](https://www.gutenberg.org/ebooks/15877), английский перевод |
| Винсент Ван Гог | Письмо брату Тео, 1882 | For great things do not just happen by impulse but are a succession of small things linked together | [WebExhibits](https://www.webexhibits.org/vangogh/letter/11/237.htm), английский перевод |
| Лев Толстой | «Три вопроса», 1903 | Самое важное время одно: сейчас; а самое важное оно потому, что в нём одном мы властны над собой | [MyBook](https://mybook.ru/author/lev-tolstoj/tri-voprosa/) |

## Озвучка

ElevenLabs, модель `eleven_v4`, голос `1wg2wOjdEWKA7yQD8Kca`. Громкость записей выровнена (−18 LUFS), формат — Opus, моно, 64 кбит/с.

Время начала каждого слова (`Quote.starts`) взято из разметки ElevenLabs. Чтобы изменить фразу или добавить новую:

1. Сверь её с первоисточником и добавь строку в таблицу.
2. Озвучь тем же голосом: `ffmpeg -i запись.mp3 -af "loudnorm=I=-18:TP=-2:LRA=11,apad=pad_dur=0.35" -ar 48000 -ac 1 -c:a libopus -b:a 64k quote_имя.ogg`.
3. Положи файл в `res/raw/`, а текст и время слов — в `Quotes.all`. `QuotesTest` проверит, что у каждого слова есть своё время.
