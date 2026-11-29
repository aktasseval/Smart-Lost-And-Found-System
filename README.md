#  Smart Lost & Found Matching System

A console-based Java application that matches lost and found campus items using a weighted scoring algorithm. It demonstrates core Object-Oriented Programming (OOP) principles, generics, custom exception handling, file persistence and a background matching thread, using only the Java standard library.

---

##  Project Overview (English)

Every day students lose phones, headphones, keys and wallets on a university campus, while security staff register the items they find. This application compares both kinds of records and suggests likely matches automatically.

- **Object-Oriented Architecture:** Abstract `ItemRecord` base class with concrete `LostItem` and `FoundItem` subclasses (inheritance, encapsulation, polymorphism via `displayInfo()`), a `Matchable` interface and composition between `ItemService` and `Repository`.
- **Smart Matching Algorithm:** Every active lost item is compared with every active found item. A similarity score (0-100) is built from category, color, location and shared words in the item name. Items from different categories are never matched.
- **Generic Repository:** `Repository<T extends ItemRecord>` combines an `ArrayList` (order) with a `HashMap` (fast lookup by ID) and is reused for both lost and found items. `HashSet` prevents duplicate matches.
- **Custom Exception Handling:** `ItemNotFoundException`, `InvalidItemException` and `AlreadyDeliveredException` enforce the business rules.
- **File Persistence:** Records are saved to and loaded from `data/*.txt` files (`|` separated, with an escape mechanism for `|` inside descriptions).
- **Background Thread:** `AutoMatchingThread` scans the records every 30 seconds, reports only *new* matches and shuts down safely when the program exits.

## 🇹🇷 Proje Özeti (Türkçe)

Bir üniversite kampüsünde her gün telefon, kulaklık, anahtar ve cüzdan gibi eşyalar kayboluyor; güvenlik görevlileri ise bulunan eşyaları kaydediyor. Bu uygulama iki kayıt türünü karşılaştırarak olası eşleşmeleri otomatik olarak öneriyor.

- **Nesne Yönelimli Mimari:** `ItemRecord` soyut sınıfından türetilen `LostItem` ve `FoundItem`, `Matchable` arayüzü ve `ItemService` - `Repository` arasında composition ilişkisi.
- **Akıllı Eşleştirme:** Her aktif kayıp eşya, aktif bulunan eşyalarla karşılaştırılır. Kategori, renk, konum ve eşya adındaki ortak kelimeye göre 0-100 arası puan hesaplanır. Kategorisi farklı eşyalar hiçbir zaman eşleştirilmez.
- **Generic Repository:** `Repository<T extends ItemRecord>` sınıfı hem kayıp hem bulunan eşyalar için kullanılır. `ArrayList` sırayı, `HashMap` ID ile hızlı erişimi sağlar. `HashSet` tekrarlanan eşleşmeleri engeller.
- **Özel İstisna Yönetimi:** `ItemNotFoundException`, `InvalidItemException` ve `AlreadyDeliveredException`.
- **Dosya Kalıcılığı:** Kayıtlar `data/*.txt` dosyalarına yazılır ve açılışta geri yüklenir (`|` ayıracı, açıklamalardaki `|` karakteri için kaçış yöntemiyle).
- **Arka Plan Thread'i:** `AutoMatchingThread` her 30 saniyede bir kayıtları tarar, sadece *yeni* eşleşmeleri bildirir ve program kapanırken güvenli şekilde durur.

---

##  Scoring Rules / Puanlama

| Matching property / Eşleşen özellik | Points / Puan |
| --- | --- |
| Same category / Aynı kategori | +40 |
| Same color / Aynı renk | +20 |
| Same location / Aynı konum | +25 |
| Shared word in item name / İsimde ortak kelime | +15 |
| **Maximum / Maksimum** | **100** |

| Score / Puan | Result / Sonuç |
| --- | --- |
| 80 - 100 | High-probability match / Yüksek olasılıklı eşleşme |
| 60 - 79 | Possible match / Olası eşleşme |
| 0 - 59 | Not suggested / Eşleşme önerilmez |

Text is normalized before comparison (lowercase, Turkish `ı/i` folded) so `AIRPODS` and `AirPods` are treated as the same word.

##  Matching Flow / Eşleştirme Akışı

```text
runMatching()
  ├─ take a copy of the lost and found lists
  ├─ for every ACTIVE lost item
  │    └─ for every ACTIVE found item
  │         ├─ different category?  -> score 0, skip
  │         ├─ +40 category
  │         ├─ same color?          -> +20
  │         ├─ same location?       -> +25
  │         ├─ shared name word?    -> +15
  │         └─ total >= 60          -> create Match
  ├─ sort by score (highest first)
  └─ add only the pairs not seen before (HashSet key "lostId-foundId")
```

---

##  Architecture & Class Diagram

```mermaid
classDiagram
    class ItemRecord {
        <<abstract>>
        -int id
        -String name
        -String category
        -String color
        -String location
        -String description
        -LocalDate reportDate
        -Status status
        +displayInfo()*
    }

    class LostItem {
        -String ownerName
        -String contact
        -static int lastId
        +nextId() int
    }

    class FoundItem {
        -String finderName
        -String handedToUnit
        -static int lastId
        +nextId() int
    }

    class Match {
        -int lostId
        -int foundId
        -LocalDate createdAt
        -Status status
    }

    class Detail {
        -int categoryPts
        -int colorPts
        -int locationPts
        -int namePts
        +getScore() int
        +getExplanation() String
    }

    class Matchable {
        <<interface>>
        +calculateScore(LostItem, FoundItem) int
    }

    class Repository~T~ {
        -List~T~ items
        -Map index
        +add(T item)
        +remove(int id)
        +findById(int id)
        +getAll()
    }

    class MatchingService {
        +findMatches(lostList, foundList)
        +breakdown(LostItem, FoundItem) int[]
        +normalize(String) String
    }

    class ItemService {
        -Set matchKeys
        +addLost(...)
        +addFound(...)
        +runMatching() List
        +deliver(int foundId, int lostId)
    }

    class StatisticsService {
        +buildReport() String
    }

    class FileManager {
        +loadLostItems()
        +loadFoundItems()
        +loadMatches()
        +saveAll(...)
    }

    class AutoMatchingThread {
        -boolean running
        +run()
        +shutdown()
    }

    ItemRecord <|-- LostItem
    ItemRecord <|-- FoundItem
    Match *-- Detail : inner class
    Matchable <|.. MatchingService
    ItemService *-- Repository : lost + found
    ItemService --> MatchingService : uses
    ItemService o-- Match
    StatisticsService --> ItemService : reads
    AutoMatchingThread --> ItemService : scans
    FileManager ..> LostItem : loads / saves
    FileManager ..> FoundItem : loads / saves
    FileManager ..> Match : loads / saves
```

###  Project Structure

```text
LostAndFoundSystem/
├── src/
│   ├── app/            Main.java
│   ├── model/          ItemRecord, LostItem, FoundItem, Match
│   ├── service/        ItemService, MatchingService, StatisticsService
│   ├── repository/     Repository
│   ├── interfaces/     Matchable
│   ├── storage/        FileManager
│   ├── exceptions/     ItemNotFoundException, InvalidItemException, AlreadyDeliveredException
│   └── threading/      AutoMatchingThread
└── data/               lost_items.txt, found_items.txt, matches.txt (created automatically)
```

##  Exception Hierarchy & Business Rules

| Exception Class | Trigger Condition |
| --- | --- |
| `ItemNotFoundException` | Fired when an item is searched by an ID that does not exist. |
| `InvalidItemException` | Fired for an empty name, an invalid category/location or a duplicate ID. |
| `AlreadyDeliveredException` | Fired when an item that was already delivered is delivered again. |

## Data Files / Veri Dosyaları

Each record is one line, fields separated by `|`. A `|` inside a field is stored as `\|`, a backslash as `\\` and a line break as `\n`.

```text
1001|AirPods|Elektronik|Beyaz|Kütüphane|Siyah kılıf \| çizik|29.11.2026|ACTIVE|Ahmet|555
```

Files are written to a temporary file first and then moved over the old one, so a failed write cannot corrupt existing data. Corrupted lines are skipped with a warning instead of crashing the program.

---

##  Tech Stack & Tools

- **Language:** Java 8+ (tested with JDK 21)
- **Core Libraries:** Java Collections Framework (`ArrayList`, `HashMap`, `HashSet`), `java.nio.file`, `java.time`, Threads
- **Environment:** NetBeans IDE / Apache Ant
- **Version Control:** Git & GitHub

##  How to Run

Clone the repository:

```bash
git clone https://github.com/aktasseval/Smart-Lost-And-Found-System.git
cd Smart-Lost-And-Found-System
```

Compile the project (Linux / macOS / Git Bash):

```bash
javac -encoding UTF-8 -d build/classes $(find src -name "*.java")
```

Run the application from the project root (the `data/` folder is created there):

```bash
java -cp build/classes app.Main
```

(Alternatively, open the project directly in NetBeans, set the main class to `app.Main` and press **F6**. On Windows terminals use `chcp 65001` first if Turkish characters look broken.)

##  Menu

```text
===================================
     KAMPÜS KAYIP EŞYA SİSTEMİ
===================================
1 - Kayıp eşya bildir
2 - Bulunan eşya kaydet
3 - Tüm kayıtları listele
4 - Eşya ara
5 - Akıllı eşleştirme yap
6 - Eşleşmeleri görüntüle
7 - Eşya teslim işlemi
8 - İstatistikleri görüntüle
9 - Kayıtları dosyaya kaydet
0 - Çıkış
===================================
```

##  Example Console Output

```text
Dosyalardan yüklendi: 0 kayıp, 0 bulunan, 0 eşleşme.
[SİSTEM] Otomatik kontrol başladı.

--- Kayıp eşya bildirimi ---
Kayıp bildirimi alındı. ID: 1001

--- Bulunan eşya kaydı ---
Bulunan eşya kaydedildi. ID: 2001

1 yeni eşleşme bulundu:
----------------------------------------
85 / 100  Yüksek olasılıklı eşleşme
Kayıp   : [1001] AirPods - Beyaz · Elektronik · Kütüphane
Bulunan : [2001] Kablosuz Kulaklık - beyaz · Elektronik · Kütüphane
Kategori +40 · Renk +20 · Konum +25
Durum: Aktif | Tarih: 29.11.2026
```

Background thread notification:

```text
[13:30:00] Kayıtlar taranıyor...
[13:30:00] Yeni eşleşme bulunamadı.
[13:30:30] Kayıtlar taranıyor...
[13:30:30] Yeni eşleşme bulundu!
Kayıp ID: 1001
Bulunan ID: 2001
Eşleşme: %85
```

Statistics screen:

```text
========== İSTATİSTİKLER ==========

Toplam kayıp bildirim      : 1
Toplam bulunan eşya        : 2
Aktif kayıp bildirim       : 0
Teslim edilen eşya         : 1

Yüksek puanlı eşleşme      : 0
Olası eşleşme              : 0

En çok kaybolan kategori   : Elektronik
En çok bildirim konumu     : Kütüphane
===================================
```

##  Tested Scenarios

| Scenario | Result |
| --- | --- |
| Create two records with the same ID | Rejected (`InvalidItemException`) |
| Search for a non-existent ID | `ItemNotFoundException` |
| Same category, color and location | 85 points |
| Completely different items | No match created |
| Scan the same items again | No duplicate match |
| Match a delivered item | Excluded from new matches |
| Deliver an item twice | `AlreadyDeliveredException` |
| Close and reopen the program | Records are loaded from `data/` |
| Add records while the thread runs | No data corruption |
| Exit the program | Thread stops safely |

##  Possible Improvements

- Blacklist for users who repeatedly submit fake reports
- Extra points for shared words in the description (ignoring stop words)
- A GUI or web front end instead of the console
