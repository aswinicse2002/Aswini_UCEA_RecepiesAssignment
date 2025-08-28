# Recipe Explorer – Full‑Stack Assignment

A full-stack project to parse a large recipes dataset, store it in MySQL, expose a Spring Boot REST API with search & pagination, and a React UI to explore results.

---

## Table of Contents

- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Database Schema](#database-schema)
- [Backend Setup (Spring Boot)](#backend-setup-spring-boot)
- [JSON Import & NaN Handling](#json-import--nan-handling)
- [CORS](#cors)
- [API Reference](#api-reference)
- [Frontend Setup (React)](#frontend-setup-react)
- [How to Use (End-to-End)](#how-to-use-end-to-end)
- [Postman Examples](#postman-examples)
- [Troubleshooting](#troubleshooting)
- [Notes & Assumptions](#notes--assumptions)
- [Developing in VS Code](#developing-in-vs-code)
- [Git & GitHub (single repo with backend + frontend)](#git--github-single-repo-with-backend--frontend)

---

## Tech Stack

**Backend:** Java 17+, Spring Boot, Spring Data JPA, Spring Web  
**DB:** MySQL 8+ (JSON column support)  
**Frontend:** React (CRA or Vite), plain CSS (no Tailwind)  
**Build Tools:** Maven / npm

---

## Project Structure

```
recipe-assignment/
├── backend/
│   ├── src/main/java/com/assignment/securin/
│   │   ├── controller/RecipeController.java
│   │   ├── entity/Recipe.java
│   │   ├── repository/RecipeRepository.java
│   │   ├── specification/RecipeSpecifications.java
│   │   ├── service/RecipeService.java
│   │   └── RecipeApplication.java
│   ├── src/main/resources/
│   │   └── application.properties
│   ├── pom.xml
│   └── data/US_recipes.json
│
├── frontend/
│   ├── src/
│   │   ├── Recipes.js
│   │   ├── Recipes.css
│   │   └── index.js
│   ├── package.json
│   └── public/index.html
└── README.md
```

---

## Database Schema

```sql
CREATE TABLE IF NOT EXISTS recipes (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  cuisine VARCHAR(255),
  title VARCHAR(255),
  rating FLOAT,
  prep_time INT,
  cook_time INT,
  total_time INT,
  description TEXT,
  nutrients JSON,              -- stored as JSON array of strings
  serves VARCHAR(255)
);
```

`nutrients` is saved as a JSON array of strings, e.g.

```json
["calories: 389 kcal", "carbohydrateContent: 48 g", "..."]
```

---

## Backend Setup (Spring Boot)

### 1) Create MySQL DB

```sql
CREATE DATABASE recipesdb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 2) Configure `application.properties`

```properties
server.port=8080

spring.datasource.url=jdbc:mysql://localhost:3306/recipesdb?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=your_password

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQL8Dialect

# (Optional) Increase JSON/Lob handling
spring.jpa.properties.hibernate.jdbc.lob.non_contextual_creation=true
```

**Key imports (to avoid IDE confusion):**

```java
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
```

### 3) Build & Run

```bash
cd backend
mvn spring-boot:run
```

Backend runs at **http://localhost:8080**.

---

## JSON Import & NaN Handling

The dataset may contain `NaN` in numeric fields (`rating`, `prep_time`, `cook_time`, `total_time`).  
**Requirement:** store such invalid numbers as `NULL` in DB.

Sample helpers used during JSON parsing (e.g., in a `CommandLineRunner`):

```java
private Float toNullableFloat(Object o) {
  try {
    if (o == null) return null;
    float v = Float.parseFloat(o.toString());
    if (Float.isNaN(v) || Float.isInfinite(v)) return null;
    return v;
  } catch (Exception e) { return null; }
}

private Integer toNullableInt(Object o) {
  try {
    if (o == null) return null;
    int v = (int) Double.parseDouble(o.toString()); // handles "100.0" too
    return v;
  } catch (Exception e) { return null; }
}
```

Convert the `nutrients` object → list of `"key: value"` strings, then serialize to a JSON array (String) before saving.

---

## CORS

If calling from React (**http://localhost:3000**), enable CORS in Spring:

```java
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Bean
public WebMvcConfigurer corsConfigurer() {
  return new WebMvcConfigurer() {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
      registry.addMapping("/api/**")
              .allowedOrigins("http://localhost:3000")
              .allowedMethods("GET","POST","PUT","DELETE","OPTIONS")
              .allowCredentials(true);
    }
  };
}
```

---

## API Reference

### 1) Get All Recipes (Paginated, default sort: `rating DESC`)

```
GET /api/recipes?page=1&limit=10
```

**Response**

```json
{
  "page": 1,
  "limit": 10,
  "total": 50,
  "data": [
    {
      "id": 1,
      "title": "Sweet Potato Pie",
      "cuisine": "Southern Recipes",
      "rating": 4.8,
      "prep_time": 15,
      "cook_time": 100,
      "total_time": 115,
      "description": "Shared from a Southern recipe...",
      "nutrients": [
        "calories: 389 kcal",
        "carbohydrateContent: 48 g",
        "cholesterolContent: 78 mg",
        "fiberContent: 3 g",
        "proteinContent: 5 g",
        "saturatedFatContent: 10 g",
        "sodiumContent: 254 mg",
        "sugarContent: 28 g",
        "fatContent: 21 g"
      ],
      "serves": "8 servings"
    }
  ]
}
```

### 2) Search Recipes (Filters + Pagination)

```
GET /api/recipes/search?title=pie&cuisine=Southern&rating=>=4.5&total_time<=60&page=1&limit=10
```

**Supported Query Params**

- `title` – partial, case-insensitive
- `cuisine` – partial, case-insensitive
- `rating` – comparison string: `>=4.0`, `<=3.5`, `=4.8`, etc.
- `total_time` – comparison string: `<=30`, `>60`, `>=45`, etc.
- `page` / `limit` – pagination (same as list)

**Response shape** (same as list):

```json
{
  "page": 1,
  "limit": 10,
  "total": 7,
  "data": [
    /* paged items */
  ]
}
```

> Default sorting is by `rating DESC`.  
> You _can_ make sorting dynamic by adding `sort` & `order` query params and mapping to `Sort.by(...)`.

---

## Frontend Setup (React)

### 1) Install & Run

```bash
cd frontend
npm install
npm start
```

App runs at **http://localhost:3000**.

### 2) Configure API Base (optional)

Create `.env` in `frontend/`:

```
REACT_APP_API_BASE=http://localhost:8080
```

### UI Features

- Header filters: Title, Cuisine, Rating (tiers), Time (tiers)
- **Search** → calls `/api/recipes/search` with pagination
- **Reset** → returns to `/api/recipes` default paginated view
- **Row click** → opens details drawer (description, time breakdown, nutrition table)
- Pagination options: **15 / 25 / 50** per page

---

## How to Use (End-to-End)

1. Start MySQL and create DB.
2. Start backend:
   ```bash
   cd backend && mvn spring-boot:run
   ```
3. Confirm endpoints with Postman/cURL.
4. Start frontend:
   ```bash
   cd frontend && npm start
   ```
5. Use filters in the UI:
   - Title (e.g., `pie`)
   - Cuisine (e.g., `southern`)
   - Rating / Time tiers  
     Click **Search** to apply (pagination preserved), **Reset** to go back to list.

---

## Postman Examples

**All (page 1, 10 per page)**

```
GET http://localhost:8080/api/recipes?page=1&limit=10
```

**Title contains “pie” & rating ≥ 4.5**

```
GET http://localhost:8080/api/recipes/search?title=pie&rating=>=4.5&page=1&limit=10
```

**Cuisine contains “southern” & total time ≤ 60 (page 2)**

```
GET http://localhost:8080/api/recipes/search?cuisine=southern&total_time<=60&page=2&limit=10
```

**cURL**

```bash
curl "http://localhost:8080/api/recipes/search?title=pie&cuisine=southern&rating=>=4.5&page=1&limit=10"
```

---

## Troubleshooting

**CORS error in browser**

- Ensure CORS config allows `http://localhost:3000` for `/api/**`.
- Restart backend after changes.

**Search returns full list (not paginated)**

- Ensure `/api/recipes/search` uses `Pageable` + `Page<Recipe>` and returns `{ page, limit, total, data }`.

**Cuisine filter not working**

- In `RecipeSpecifications.hasCuisine`, use partial match:
  ```java
  cb.like(cb.lower(root.get("cuisine")), "%" + cuisine.toLowerCase() + "%");
  ```

**NaN in JSON import throws error**

- Coerce numeric fields to `NULL` when NaN/invalid (see [NaN Handling](#json-import--nan-handling)).

**Import fails for `Sort`**

- Use correct import:
  ```java
  import org.springframework.data.domain.Sort;
  ```

**MySQL JSON column error**

- Ensure MySQL 8+, and column defined as `JSON`.
- For local dev, verify `sql_mode` permits JSON and your user has proper privileges.

---

## Notes & Assumptions

- `nutrients` are persisted/returned as **list of strings** (not nested object) to match the UI.
- Default sort is **rating DESC** as per assignment.
- Search operators for `rating` / `total_time` are passed as strings (e.g., `>=4.0`, `<=60`).

---

## Developing in VS Code

1. **Open the folder**

   - `File → Open Folder…` and select `recipe-assignment/`

2. **Create the README**

   - Right‑click project root → **New File** → name it `README.md`
   - Paste the contents of this file.

3. **Recommended extensions**

   - “Extension Pack for Java” (backend)
   - “Spring Boot Extension Pack”
   - “Java Test Runner”
   - “ESLint” & “Prettier” (frontend)
   - “Markdown All in One” (for README)

4. **Run**
   - Backend: integrated terminal → `cd backend && mvn spring-boot:run`
   - Frontend: integrated terminal → `cd frontend && npm start`

---

## Git & GitHub (single repo with backend + frontend)

```bash
# from recipe-assignment/
git init
git add .
git commit -m "Recipe Explorer: backend + frontend + README"

# create repo on GitHub (or use CLI)
# then add remote and push:
git remote add origin https://github.com/<your-username>/<your-repo>.git
git branch -M main
git push -u origin main
```

> If you already have separate code folders, move them under `backend/` and `frontend/` inside the same repo and commit again.

---

Happy hacking! 🍲
