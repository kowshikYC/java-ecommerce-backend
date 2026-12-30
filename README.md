# Java E-commerce Backend

Manage a local [Fake Store](https://fakestoreapi.com/products) catalog with Spring Boot, Spring Data JPA, Jakarta Validation, and H2. This project follows the [reference API](https://github.com/Kolisettyjaswanth/JAVA-Ecomerce-backend) and adds live import, paginated queries, structured errors, and an automated Postman collection.

## Run locally

Install JDK 17 and use the included Maven wrapper. The first build downloads Maven and its dependencies.

```sh
git clone https://github.com/kowshikYC/java-ecommerce-backend.git
cd java-ecommerce-backend
```

On Windows PowerShell, run

```powershell
.\mvnw.cmd clean verify
java -jar target/java-ecommerce-backend-1.0.0.jar
```

On macOS or Linux, run

```sh
./mvnw clean verify
java -jar target/java-ecommerce-backend-1.0.0.jar
```

Open [the catalog](http://127.0.0.1:8081/products) or [the first five products](http://127.0.0.1:8081/products?page=0&size=5). Press Ctrl+C to stop the server.

## Fake Store data

By default, the first launch loads [20 products](src/main/resources/products.json) fetched from the Fake Store API. This snapshot works offline. To fetch directly from Fake Store instead, start the JAR with a fresh database and internet access.

```sh
java -jar target/java-ecommerce-backend-1.0.0.jar --store.catalog-source=LIVE --spring.datasource.url=jdbc:h2:file:./data/live
```

The server sends a single GET to Fake Store in live mode. It assigns IDs locally in import order. All creates, updates, and deletes affect only H2. The import marker and products are committed together, so restarting preserves changes even after deleting every product. If the live import fails, startup fails and the next launch can retry.

| Environment variable | Default | Purpose |
| --- | --- | --- |
| `PORT` | `8081` | Local HTTP port on 127.0.0.1 |
| `STORE_PATH` | `./data/store` | H2 file path relative to the launch directory, without the extension |
| `CATALOG_SOURCE` | `SNAPSHOT` | `SNAPSHOT` or `LIVE` for the first import only |

## Product endpoints

| Method | Path | Success |
| --- | --- | --- |
| POST | `/products` | 201 Created, saved product and a `Location` header |
| GET | `/products` | 200 OK, all products in ascending ID order |
| GET | `/products?page=0&size=5` | 200 OK, one page and its metadata |
| GET | `/products/{id}` | 200 OK, one product |
| PUT | `/products/{id}` | 200 OK, fully replaced product |
| DELETE | `/products/{id}` | 204 No Content, empty body |

Supplying either `page` or `size` enables database pagination. The first page is 0 and the default size is 10. Sizes range from 1 to 100. Page numbers are capped at 21,474,836 to keep JPA offsets in range. The response includes `content`, `number`, `size`, `totalElements`, `totalPages`, `first`, and `last`. Pages past the end return an empty `content` array.

### Create or replace a product

Send raw JSON with `Content-Type: application/json`. All fields below are required. A request body ID is ignored. Use the ID returned by POST in the URL for subsequent requests.

```json
{
  "title": "Canvas daypack",
  "price": 35.50,
  "description": "A lightweight daypack with a padded pocket.",
  "category": "bags",
  "image": "https://example.com/daypack.png",
  "rating": { "rate": 4.5, "count": 12 }
}
```

- Title and category must be nonblank and at most 255 characters. Description must be nonblank and at most 4,000 characters.
- Image must be an HTTP or HTTPS URL of at most 2,048 characters.
- Price must be nonnegative with up to 10 integer digits and two fractional digits. Rating must be between 0 and 5 with up to two fractional digits. Count must be a nonnegative integer.

### Error responses

`GlobalExceptionHandler` returns 400 for malformed JSON, failed validation, and invalid path or query parameters. A valid positive ID that has no matching product returns 404 for GET, PUT, and DELETE. For example, requesting `GET /products/999` on a fresh database returns

```json
{
  "status": 404,
  "message": "Product 999 was not found",
  "path": "/products/999",
  "errors": {}
}
```

For validation failures, `errors` maps each invalid field, including nested fields such as `rating.rate`, to a message.

## Tests

The Maven `verify` step runs the Spring Boot integration tests against isolated in-memory H2 databases. The tests cover the seed catalog, CRUD, input validation, pagination, and repeated initialization.

With the server running, import [Products.postman_collection.json](postman/Products.postman_collection.json) into Postman and run the entire collection in order. The collection uses `http://127.0.0.1:8081` by default. Change `baseUrl` for a different port. It creates a temporary product, stores its ID, checks successful and rejected requests, and deletes the product. Run against an isolated catalog to keep the page comparisons consistent.

To run the same collection from a second terminal with Postman CLI, use

```sh
postman collection run postman/Products.postman_collection.json
```

[Postman test results](postman/results.xml) cover 19 requests and 45 assertions, with zero failures.
