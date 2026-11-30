```
Архитектура веб-приложения (React + Jakarta EE REST API)

+----------------------------------------+
|          Веб-браузер (Клиент)          |
|       (React SPA: Компоненты UI)       |
+----------------------------------------+
                    |
                    | HTTP Requests / JSON Responses
                    v
+----------------------------------------+
|         REST Controller Layer          |
|     (Jakarta RESTful Web Services)     |
|   (MovieResource / SpecialResource)    |
+----------------------------------------+
                    |
                    v
+----------------------------------------+
|    Service Layer (Jakarta CDI Bean)    |
|             (MovieService)             |
+----------------------------------------+
                    |
                    v
+----------------------------------------+
|            Repository Layer            |
|  (MovieRepository / PersonRepository)  |
|          (EntityManager API)           |
+----------------------------------------+
                    |
                    v
+----------------------------------------+
|          PostgreSQL Database           |
|        (Таблицы: movie, person)        |
+----------------------------------------+
```