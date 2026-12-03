# Bank Transfer System

Full-Stack Software Development Assignment 01. Built with Java 21, Spring Boot, Thymeleaf and MySQL.

## Run locally

1. Start MySQL. The application defaults to `127.0.0.1:3306`, user `root` and a blank password. Set `BANK_DB_PORT`, `BANK_DB_USER` and `BANK_DB_PASSWORD` as needed, or copy `secrets.properties.example` to `secrets.properties` and edit the local copy.
2. Run `./mvnw spring-boot:run` on Linux or macOS, or `.\mvnw.cmd spring-boot:run` on Windows.
3. Open `http://localhost:8080`. The application creates `bank_db`, three customers with LKR 85,000 in total, and account `999999` for fees.

Use `bank.transfer.fee-enabled=false` to reproduce the original Tasks 9 and 10 balances against a fresh database. The final application charges 1% per successful transfer, rounded to the nearest cent using half-up rounding. The sender pays the fee in addition to the transfer amount. Deposits and withdrawals have no fee.

Select **Simulate a system failure** to throw an exception immediately after the debit. Spring rolls back the debit, and the controller records the failed attempt through a separate `REQUIRES_NEW` service.

For a Postman transfer, send `POST /transfer` with `Content-Type: application/json` and the fields `fromAccount`, `toAccount`, `amount` and `simulateFailure`. The response leads back to the dashboard. The same URL accepts the dashboard's form submissions.
