# Service Auto

Aplicație Android pentru evidența clienților, automobilelor și lucrărilor de reparație într-un service auto.

Proiect individual la disciplina „Dezvoltarea aplicațiilor mobile”, tema nr. 19.
Autor: Crivonos Stanislav, gr. Inf-232-21 (InfR-47), ULIM.

## Funcționalități

- lista comenzilor de reparație cu căutare, filtrare după status și sortare;
- adăugarea și modificarea comenzii (client, automobil, servicii, piese, urgență, reducere);
- calculul automat al costului reparației;
- detaliile comenzii, schimbarea statusului (Primit / În lucru / Finalizat), ștergerea cu confirmare;
- statistica service-ului (comenzi pe statusuri, venit, cost mediu, cel mai solicitat serviciu);
- păstrarea datelor în baza de date locală SQLite.

## Tehnologii

- Android Studio, Java
- minSdk 26, targetSdk 34
- AndroidX AppCompat, Material Components
- SQLite (`SQLiteOpenHelper`)

## Structura proiectului

```
app/src/main/java/md/ulim/serviceauto/
├── MainActivity.java          – lista comenzilor
├── OrderEditActivity.java     – adăugare / modificare
├── OrderDetailsActivity.java  – detaliile comenzii
├── StatisticsActivity.java    – statistica
├── model/RepairOrder.java     – clasa comenzii
├── model/ServiceCatalog.java  – servicii, prețuri, statusuri, calculul costului
├── data/DatabaseHelper.java   – lucrul cu SQLite
└── adapter/OrderAdapter.java  – adaptorul listei
```

## Lansare

1. Deschideți folderul proiectului în Android Studio (`File → Open`).
2. Așteptați sincronizarea Gradle.
3. Porniți aplicația pe un emulator sau dispozitiv cu Android 8.0+.
