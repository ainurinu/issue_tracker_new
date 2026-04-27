# 🐛 IssueTracker — Jira-like Client-Server System
### Java Desktop Application | Курсовой/Экзаменационный проект

---

## АРХИТЕКТУРА ПРОЕКТА

```
issue-tracker/
├── src/main/java/
│   │
│   ├── common/                          # Общий модуль (server + client)
│   │   ├── dto/
│   │   │   ├── NetworkCommand.java      # Протокол: универсальный пакет обмена
│   │   │   ├── UserDTO.java             # Data Transfer Object для User
│   │   │   ├── IssueDTO.java            # Data Transfer Object для Issue
│   │   │   ├── CommentDTO.java          # Data Transfer Object для Comment
│   │   │   └── HistoryEntryDTO.java     # Data Transfer Object для History
│   │   └── enums/
│   │       ├── Role.java                # ADMIN, DEVELOPER, TESTER
│   │       ├── IssueStatus.java         # TODO, IN_PROGRESS, DONE, BLOCKED
│   │       ├── Priority.java            # LOW, MEDIUM, HIGH, CRITICAL
│   │       └── CommandType.java         # Команды протокола TCP
│   │
│   ├── server/                          # Серверная часть
│   │   ├── model/                       # Domain layer (10+ классов)
│   │   │   ├── BaseEntity.java          # ★ abstract — общая база всех сущностей
│   │   │   ├── User.java                # ★ abstract — базовый пользователь
│   │   │   ├── Admin.java               # extends User — полный доступ
│   │   │   ├── Developer.java           # extends User — разработчик
│   │   │   ├── Tester.java              # extends User — тестировщик
│   │   │   ├── Issue.java               # Задача со state machine логикой
│   │   │   ├── Comment.java             # Комментарий к задаче
│   │   │   ├── HistoryEntry.java        # Запись истории изменений
│   │   │   └── Session.java             # Сессия аутентификации
│   │   │
│   │   ├── repository/                  # Data Access Layer
│   │   │   ├── Repository.java          # ★ interface — generic CRUD
│   │   │   ├── UserRepository.java      # ★ interface — extends Repository<User>
│   │   │   ├── IssueRepository.java     # ★ interface — extends Repository<Issue>
│   │   │   ├── CommentRepository.java   # ★ interface
│   │   │   ├── HistoryRepository.java   # ★ interface
│   │   │   └── impl/
│   │   │       ├── AbstractFileRepository.java  # ★ abstract + generics + ConcurrentHashMap
│   │   │       ├── FileUserRepository.java      # Java Serialization (.ser)
│   │   │       ├── FileIssueRepository.java     # Java Serialization (.ser)
│   │   │       ├── FileCommentRepository.java   # Java Serialization (.ser)
│   │   │       └── FileHistoryRepository.java   # Java Serialization (.ser)
│   │   │
│   │   ├── service/                     # Business Logic Layer
│   │   │   ├── AuthService.java         # ★ interface
│   │   │   ├── IssueService.java        # ★ interface
│   │   │   ├── CommentService.java      # ★ interface
│   │   │   ├── ServiceException.java    # Checked exception для бизнес-ошибок
│   │   │   └── impl/
│   │   │       ├── AuthServiceImpl.java    # Login/Register/Session + role factory
│   │   │       ├── IssueServiceImpl.java   # CRUD + state machine + permissions
│   │   │       └── CommentServiceImpl.java # Комментарии с валидацией
│   │   │
│   │   ├── network/                     # Server transport layer
│   │   │   ├── IssueTrackerServer.java  # ★ TCP ServerSocket + ExecutorService (threads)
│   │   │   ├── ClientHandler.java       # ★ Runnable — один поток на клиента
│   │   │   └── ServiceRegistry.java     # DI-контейнер (dependency injection)
│   │   │
│   │   └── util/
│   │       ├── AppLogger.java           # ★ Async logger: BlockingQueue + writer Thread
│   │       └── PasswordUtil.java        # SHA-256 hashing
│   │
│   └── client/                          # Клиентская часть (Swing GUI)
│       ├── ClientApp.java               # Точка входа клиента
│       ├── network/
│       │   ├── ServerConnection.java    # TCP Socket клиент
│       │   └── ServerAPI.java           # Высокоуровневый фасад API
│       └── gui/
│           ├── LoginFrame.java          # Окно входа/подключения
│           ├── RegisterDialog.java      # Диалог регистрации
│           ├── panels/
│           │   └── DashboardFrame.java  # Главный дашборд (JTable + фильтры)
│           └── dialogs/
│               ├── CreateIssueDialog.java   # Форма создания задачи
│               └── IssueDetailDialog.java   # Детали: редактирование + комментарии + история
```

---

## UML-ОПИСАНИЕ КЛАССОВ

### Иерархия наследования (Inheritance)
```
BaseEntity (abstract)
├── User (abstract)
│   ├── Admin
│   ├── Developer
│   └── Tester
├── Issue
├── Comment
└── HistoryEntry
```

### Иерархия интерфейсов (Interfaces)
```
Repository<T, ID>
├── UserRepository   → FileUserRepository
├── IssueRepository  → FileIssueRepository
├── CommentRepository → FileCommentRepository
└── HistoryRepository → FileHistoryRepository

AuthService    → AuthServiceImpl
IssueService   → IssueServiceImpl
CommentService → CommentServiceImpl
```

### Полиморфизм (Polymorphism)
```java
// User.canCreateIssue() / canDeleteIssue() / canManageUsers() / canChangeStatus()
// Каждый подкласс возвращает свои значения:
Admin.canDeleteIssue()  → true   (полный доступ)
Developer.canDeleteIssue() → false
Tester.canDeleteIssue()    → false

// Статус-машина в Issue.canTransitionTo()
TODO        → IN_PROGRESS, BLOCKED
IN_PROGRESS → DONE, BLOCKED
BLOCKED     → IN_PROGRESS, TODO
DONE        → (терминальный, только Admin может обойти)
```

---

## ОПИСАНИЕ КЛЮЧЕВЫХ РЕШЕНИЙ

### 1. OOP — Где реализовано

| Принцип | Класс/Интерфейс | Описание |
|---------|----------------|----------|
| Абстрактный класс | `BaseEntity` | id, createdAt, updatedAt, abstract `toLogString()` |
| Абстрактный класс | `User` | username, role, abstract методы прав доступа |
| Наследование | `Admin/Developer/Tester extends User` | Иерархия из 3 уровней |
| Полиморфизм | `User.canCreateIssue()` и др. | Каждая роль переопределяет поведение |
| Интерфейс | `Repository<T, ID>` | Generic CRUD-контракт |
| Интерфейс | `AuthService`, `IssueService` | Сервисный слой |
| Абстрактный класс | `AbstractFileRepository<T>` | Дженерик-база с сериализацией |
| Инкапсуляция | Все классы | private поля + геттеры/сеттеры |
| Полиморфизм | `AbstractTableModel` | `IssueTableModel` переопределяет методы JTable |

### 2. Collections — Где используется

| Коллекция | Где | Назначение |
|-----------|-----|-----------|
| `ConcurrentHashMap<Integer, T>` | `AbstractFileRepository.store` | Thread-safe хранилище сущностей |
| `ConcurrentHashMap<String, Session>` | `AuthServiceImpl.sessions` | Активные сессии пользователей |
| `ArrayList<Issue>` | `Issue.comments`, `Issue.history` | Комментарии и история задачи |
| `List<T>` (ArrayList) | Все `findAll()` методы | Результаты поиска |
| `BlockingQueue<String>` (LinkedBlockingQueue) | `AppLogger.logQueue` | Очередь лог-сообщений (Producer-Consumer) |
| `Map<String, Object>` (HashMap) | `NetworkCommand.params` | Параметры протокола |

### 3. File I/O / Serialization

Реализовано через **Java Object Serialization** (`.ser` файлы):
- `AbstractFileRepository.load()` — `ObjectInputStream` десериализует `Map<Integer, T>`
- `AbstractFileRepository.persist()` — `ObjectOutputStream` сериализует хранилище
- Хранятся 4 файла: `data/users.ser`, `data/issues.ser`, `data/comments.ser`, `data/history.ser`
- Логи пишутся в `data/app.log` через `PrintWriter` + `FileWriter(append=true)`

### 4. Multithreading

| Поток | Класс | Паттерн |
|-------|-------|---------|
| Main server thread | `IssueTrackerServer` | Accept loop |
| Client handler threads | `ClientHandler implements Runnable` | Thread Pool |
| Thread pool | `Executors.newFixedThreadPool(20)` | ExecutorService |
| Logger writer | `AppLogger.writerThread` | Daemon thread |
| Log queue | `LinkedBlockingQueue<String>` | Producer-Consumer |
| Swing workers | `SwingWorker` (все GUI actions) | EDT + background thread |
| Thread safety | `ConcurrentHashMap`, `synchronized`, `AtomicInteger` | Lock/Atomic |

### 5. Client-Server Architecture

```
CLIENT                          SERVER
------                          ------
ClientApp                       IssueTrackerServer
    ↓                               ↓ (accept loop)
LoginFrame                      ClientHandler (Thread)
    ↓                               ↓
ServerAPI  ←──TCP Socket──→    dispatch() → Service → Repository
    ↓              ObjectStream       ↓                    ↓
DashboardFrame                  Business Logic         .ser files
IssueDetailDialog               State Machine
```

- Протокол: `NetworkCommand` (Java Serializable) через `ObjectInputStream/ObjectOutputStream`
- Порт: 9090 (TCP)
- Каждый клиент → отдельный `ClientHandler` в thread pool

---

## ИНСТРУКЦИЯ ЗАПУСКА

### Требования
- Java 11+ (JDK для компиляции, JRE для запуска)

### Шаг 1 — Компиляция

```bash
# Перейти в корень проекта
cd issue-tracker

# Собрать все исходники
mkdir -p out/classes dist

find src/main/java -name "*.java" > sources.txt

javac -encoding UTF-8 \
      -sourcepath src/main/java \
      -cp src/main/java \
      -d out/classes \
      @sources.txt
```

### Шаг 2 — Создание JAR

```bash
# Server JAR
cd out/classes
jar cfe ../../dist/server.jar server.network.IssueTrackerServer .
cd ../..

# Client JAR (тот же classpath — все классы в одном out)
cd out/classes
jar cfe ../../dist/client.jar client.ClientApp .
cd ../..
```

### Шаг 3 — Запуск сервера

```bash
# В отдельном терминале:
java -jar dist/server.jar
```

Сервер запустится на порту 9090. Создастся папка `data/` с файлами сериализации.

По умолчанию создаётся admin пользователь: **admin / admin123**

### Шаг 4 — Запуск клиента

```bash
# В другом терминале (можно несколько — многопоточность!):
java -jar dist/client.jar

# Или с кастомным хостом/портом:
java -jar dist/client.jar localhost 9090
```

### Шаг 5 — Использование

1. Войдите как `admin` / `admin123`
2. Создайте задачи кнопкой **+ New Issue**
3. Дважды кликните на задачу для редактирования
4. Зарегистрируйте новых пользователей через кнопку **Register**
5. Назначайте исполнителей и меняйте статусы
6. Используйте фильтры по статусу, приоритету, поиску

### Альтернативный запуск без JAR (из classpath):

```bash
# Server:
java -cp out/classes server.network.IssueTrackerServer

# Client:
java -cp out/classes client.ClientApp
```

---

## ТАБЛИЦА КРИТЕРИЕВ ОЦЕНКИ

| Критерий | Реализация | Файлы |
|----------|-----------|-------|
| **OOP: Классы и объекты (10+)** | BaseEntity, User, Admin, Developer, Tester, Issue, Comment, HistoryEntry, Session, NetworkCommand, IssueDTO, UserDTO + 5 репозиториев | `server/model/` |
| **OOP: Наследование** | BaseEntity→User→Admin/Developer/Tester; AbstractFileRepository→File*Repository | `model/User.java`, `model/Admin.java` |
| **OOP: Полиморфизм** | `User.canCreateIssue()` — 3 реализации; `AbstractTableModel` override; `toLogString()` в каждой сущности | `model/*.java`, `DashboardFrame.java` |
| **OOP: Абстрактные классы** | `BaseEntity` (abstract + abstract toLogString()), `User` (abstract + 4 abstract methods), `AbstractFileRepository` (abstract + generic) | `server/model/BaseEntity.java`, `User.java`, `AbstractFileRepository.java` |
| **OOP: Интерфейсы** | `Repository<T,ID>`, `UserRepository`, `IssueRepository`, `CommentRepository`, `HistoryRepository`, `AuthService`, `IssueService`, `CommentService` | `server/repository/*.java`, `server/service/*.java` |
| **Collections: ArrayList** | `Issue.comments`, `Issue.history`, все `findAll()` → ArrayList | `Issue.java`, `AbstractFileRepository.java` |
| **Collections: HashMap** | `NetworkCommand.params` (HashMap), `AbstractFileRepository.persist()` | `NetworkCommand.java` |
| **Collections: ConcurrentHashMap** | `AbstractFileRepository.store` (thread-safe), `AuthServiceImpl.sessions` | `AbstractFileRepository.java`, `AuthServiceImpl.java` |
| **Collections: BlockingQueue/LinkedList** | `AppLogger.logQueue = new LinkedBlockingQueue<>()` | `AppLogger.java` |
| **File I/O: Serialization** | `ObjectOutputStream/ObjectInputStream` → `data/*.ser` (4 файла), логи → `data/app.log` | `AbstractFileRepository.java`, `AppLogger.java` |
| **Multithreading: Server threads** | `Executors.newFixedThreadPool(20)`, каждый `ClientHandler implements Runnable` | `IssueTrackerServer.java`, `ClientHandler.java` |
| **Multithreading: Thread-safe data** | `ConcurrentHashMap`, `synchronized save()`, `AtomicInteger idSequence` | `AbstractFileRepository.java` |
| **Multithreading: Logger** | Отдельный daemon-поток пишет из `BlockingQueue` в файл | `AppLogger.java` |
| **Multithreading: Client** | `SwingWorker` для всех сетевых вызовов (не блокирует EDT) | Все GUI классы |
| **GUI Swing** | `JFrame`, `JTable` + `AbstractTableModel`, `JTabbedPane`, `JDialog`, `JComboBox`, `JScrollPane`, custom cell renderers | `gui/` package |
| **Client-Server** | TCP ServerSocket (9090), ObjectStream protocol, `NetworkCommand` protocol | `server/network/`, `client/network/` |
| **Авторизация с ролями** | JWT-подобные токены (UUID), 3 роли, проверка прав в каждом сервисе | `AuthServiceImpl.java`, `IssueServiceImpl.java` |
| **State Machine (статусы)** | `Issue.canTransitionTo()` — матрица переходов, Admin bypass | `Issue.java`, `IssueServiceImpl.changeStatus()` |
| **История изменений** | Автоматическая запись в `HistoryEntry` при каждом обновлении | `IssueServiceImpl.recordHistory()` |
| **Поиск и фильтрация** | По ключевому слову + статус + приоритет + assignee + project, Stream API | `IssueServiceImpl.searchIssues()`, `DashboardFrame` |
| **Приоритеты задач** | `Priority` enum: LOW, MEDIUM, HIGH, CRITICAL + цветная отрисовка в таблице | `PriorityRenderer` в `DashboardFrame` |
| **Валидация данных** | Валидация в `AuthServiceImpl` (username length, email format), `IssueServiceImpl` (title required, length), `CommentServiceImpl` | `*ServiceImpl.java` |
| **Логирование** | Async logger: каждый login/create/update/delete/changeStatus логируется | `AppLogger.java` |
| **Архитектура MVC/Layered** | Controller (ClientHandler) → Service → Repository → Model → DTO | Весь проект |
| **Разделение client/server** | Отдельные пакеты `client.*`, `server.*`, общий `common.*` | Структура проекта |

---

## СТАТИСТИКА ПРОЕКТА

- **Всего Java файлов**: 48
- **Всего строк кода**: ~3300
- **Доменных классов**: 9 (BaseEntity, User, Admin, Developer, Tester, Issue, Comment, HistoryEntry, Session)
- **Интерфейсов**: 8 (Repository + 4 специализированных + AuthService + IssueService + CommentService)
- **GUI экранов**: 5 (LoginFrame, RegisterDialog, DashboardFrame, CreateIssueDialog, IssueDetailDialog)
- **TCP команд протокола**: 18 (CommandType enum)
- **Потоков на сервере**: до 20 одновременно (thread pool) + 1 logger thread

---

## АРХИТЕКТУРНЫЕ РЕШЕНИЯ

**Почему Java Serialization вместо JSON/SQLite?**
— Без внешних зависимостей, чисто стандартная библиотека Java. Демонстрирует `Serializable` интерфейс и работу с `ObjectStream`.

**Почему ExecutorService вместо `new Thread()`?**
— Ограничение и переиспользование потоков. Защита от DoS при множестве соединений.

**Почему ConcurrentHashMap вместо Collections.synchronizedMap?**
— Лучшая производительность: read-операции не блокируют друг друга.

**Почему DTO вместо передачи доменных моделей напрямую?**
— Доменные модели содержат `passwordHash` — нельзя передавать клиенту. DTO — чистый транспортный слой.

**Почему SwingWorker во всех GUI-операциях?**
— Swing не thread-safe. Все сетевые вызовы должны выполняться вне Event Dispatch Thread.
