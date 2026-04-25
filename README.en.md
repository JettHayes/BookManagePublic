# Book Management Template

[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.2.0-6DB33F?style=flat-square&logo=springboot)](https://spring.io/projects/spring-boot)
[![Vue](https://img.shields.io/badge/Vue-3.x-4FC08D?style=flat-square&logo=vue.js)](https://vuejs.org/)
[![Vite](https://img.shields.io/badge/Vite-Frontend-646CFF?style=flat-square&logo=vite)](https://vitejs.dev/)
[![Copyright](https://img.shields.io/badge/Copyright-All_Rights_Reserved-red?style=flat-square)](https://img.shields.io/)

[**🇺🇸 English**](./README.en.md) | [**🇨🇳 中文简体**](./README.md)

---

## Overview

**Book Management Template** is a full-stack book management system template built with **Spring Boot 3** and **Vue 3 + Vite**.

This repository has been sanitized and converted into a reusable public template. It keeps the core structure for book browsing, borrowing flow, comments, ratings, recommendation logic, admin pages, and an AI reading assistant, making it suitable for full-stack practice, demos, coursework prototypes, or as a base for secondary development.

The project focuses on being readable, editable, and extensible. Private business context and personal data have been removed so you can adapt it into your own learning project or product prototype more easily.

### ✨ Highlights

- **📚 Complete feature skeleton**: Includes books, categories, borrowing, favorites, comments, ratings, recommendations, and admin modules.
- **🧩 Separated frontend and backend**: Spring Boot handles APIs, auth, cache, and recommendation logic; Vue 3 + Vite handles UI and interaction.
- **🤖 Replaceable AI integration points**: AI chat and external search placeholders are preserved for future integration with compatible services.
- **🛡️ Template-ready configuration**: Database, mail, captcha, AI, and external search settings have all been converted into generic placeholders.
- **📊 Extendable UI structure**: Includes homepage cards, rankings, user center, and admin dashboards for quick customization.

### 🛠️ Tech Stack

- **Backend**: Java 17, Spring Boot 3, Spring Security, MyBatis-Plus, Redis, JWT
- **Frontend**: Vue 3, Vite, Pinia, Vue Router, Element Plus, ECharts
- **Other capabilities**: File upload, charts, recommendation logic, streaming chat endpoints, placeholder captcha integration

### 📦 Quick Start

```bash
# 1. Clone this repository
git clone https://github.com/JettHayes/BookManagePublic.git

# 2. Enter the project directory
cd BookManagePublic

# 3. Initialize the database
# Run book-backend/src/main/resources/sql/book_recommendation_db.sql

# 4. Check backend config examples
# See application-local.example.yml / application-prod.example.yml

# 5. Start the frontend
cd book-frontend
npm install
npm run dev
```

### 📁 Project Structure

```text
book-backend/
  src/main/java/        Backend source code
  src/main/resources/   Config files and SQL bootstrap script

book-frontend/
  src/                  Frontend source code
  public/               Static assets
```

### ⚠️ Notes

- This repository is a generic template and does not include real business data or production secrets.
- AI, mail, captcha, and external search features still keep their integration points, but only with placeholders.
- Replace environment variables, branding, copy, static assets, and service endpoints before using it in a real project.

---

## ⚠️ Copyright & Usage Statement

This project is a personal portfolio showcase, and the **source code is provided for reading, learning, and inspiration only**.

**Without explicit authorization from the original author, the following are strictly prohibited:**

1. Directly copying, cloning, or redistributing this project's code.
2. Using this project code for any commercial purpose.
3. Submitting this project as your own graduation project, course project, or commercial outsourcing deliverable.

Copyright © [2026] [海际见越凌]. All Rights Reserved.
