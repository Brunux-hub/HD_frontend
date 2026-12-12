# README: Proyecto Veterinara Healthy Pets

<!-- Tabla de Contenido-->

<details>
<summary><h2 id="tabla-de-contenido">Tabla de Contenido</h2></summary>
<!-- Lista con Contenido Deplegable-->
 <ol>
   <li><a href="#acerca-del-proyecto">Acerca del Proyecto<a></li>
   <li><a href="#caracteristicas-principales">Características Principales<a></li>
   <li><a href="#despligue">Despligue de la Apllicacion<a></li>
   <li><a href="#jira">Jira<a></li>
   <li><a href="#clonar-repositorio">Inicio Rapido 🚀</a></li>
   <li><a href="#">Estructura del Proyecto 📁 </a></li>
   <li><a href="#stack-tecnologico">Stack Tecnologico<a></li>
   
 </ol>
</details>

## Acerca del Proyecto

Este proyecto consiste en el desarrollo de una aplicación web diseñada para digitalizar y optimizar la gestión interna de un veterinaria. 
La aplicación busca ofrecer una solución centralizada que permita:

- Registrar y consultar citas de forma rapida
- Realizar Seguimiento a las citas programadas
- Acceder a funcionalidades administrativas desde un perfil de administrador.


## Características Principales

- 🗃️ Registro y control de atenciones
- 📦 Gestión de pacientes y servicios veterinarios
- 💻 Interfaz amigable y responsiva

## Despligue
[VERCEL](https://hd-frontend-ten.vercel.app/)

## Jira
🔗 **Tablero Jira:**  
[TABLERO JIRA](https://utp-team-herramientas-desarrollo.atlassian.net/jira/software/projects/SCRUM/boards/1?jql=assignee+%3D+empty&atlOrigin=eyJpIjoiNDE0MjA2YjY1NTg0NGNkZDk5YjY5MjYyNTM1MWM2YTciLCJwIjoiaiJ9)

## Inicio Rápido (Fullstack) 🚀

### Opción A — Todo con Docker (recomendada)
Un solo comando levanta PostgreSQL, backend y frontend:
```bash
docker compose up --build -d
```
* Frontend: [http://localhost:3000](http://localhost:3000)
* Backend / Swagger: [http://localhost:8080/api/docs](http://localhost:8080/api/docs)
* El backend aplica el esquema (Prisma) y siembra la BD automáticamente al arrancar.
* Para ver los logs: `docker compose logs -f` · Para parar todo: `docker compose down`

### Opción B — Manual (desarrollo con hot-reload en el host)

#### 1. Levantar solo la Base de Datos PostgreSQL
```bash
docker compose up -d postgres
```
* No uses `docker compose up -d` a secas en esta modalidad: los contenedores de backend/frontend ocupan los puertos 8080 y 3000 que usarías en el host.

#### 2. Levantar el Backend (NestJS + Prisma)
En una nueva terminal:
```bash
cd backend
npm install
npm run prisma:seed    # Puebla la BD con usuarios, citas, mascotas y vacunas
npm run start:dev      # Inicia el backend en http://localhost:8080
```
* Documentación Swagger interactiva: [http://localhost:8080/api/docs](http://localhost:8080/api/docs)
* Esquema SQL y Diagrama ER: [`/schema`](./schema/ER_DIAGRAM.md)

### 3. Levantar el Frontend (Next.js)
En la raíz del proyecto:
```bash
npm install
npm run dev            # Inicia el frontend en http://localhost:3000
```
Open [http://localhost:3000](http://localhost:3000) with your browser to see the result.

<p align="right"><a href="#tabla-de-contenido">Indice</a></p>

## Estructura Del Proyecto
````
*HD_FRONTEND*/ 
├── app/                   # Enrutador App de Next.js con grupos de rutas
│   ├── (auth)/            # Rutas de autenticación
│   ├── (dashboard)/       # Rutas protegidas del panel (dashboard)
│   ├── (public)/          # Rutas de páginas públicas               
├── features/              # Organización basada en funcionalidades del sistema (componentes, etc)
├── services/              # Rutas de API   
└── lib/                   # Funciones utilitarias 
├── _components/           # Componentes de UI compartidos
├── data/                  # Archivos JSON para pruebas locales
├── assets/                # Recursos estaticos
└── styles/                # Estilos globales CSS
````

<p align="right"><a href="#tabla-de-contenido">Indice</a></p>

## Stack Tecnológico

- ![HTML](https://img.shields.io/badge/html-%23E34F26.svg?style=for-the-badge&logo=html5&logoColor=white)
- ![CSS](https://img.shields.io/badge/css-%231572B6.svg?style=for-the-badge&logo=css3&logoColor=white)
- ![JavaScript](https://img.shields.io/badge/javascript-%23323330.svg?style=for-the-badge&logo=javascript&logoColor=%23F7DF1E)
- ![TypeScript](https://img.shields.io/badge/TYPESCRIPT-3178C6?style=for-the-badge&logo=typescript&logoColor=white)
- ![React](https://img.shields.io/badge/REACT-%2361DAFB?style=for-the-badge&logo=react&logoColor=%23fff&labelColor=%2303C4E8&color=%2303C4E8)
- ![Next.js](https://img.shields.io/badge/NEXT.JS-000000?style=for-the-badge&logo=nextdotjs&logoColor=white)
- ![Tailwind CSS](https://img.shields.io/badge/TAILWIND_CSS-06B6D4?style=for-the-badge&logo=tailwindcss&logoColor=white)
- ![shadcn/ui](https://img.shields.io/badge/SHADCN/UI-000000?style=for-the-badge&logo=shadcnui&logoColor=white)
- ![Node](https://img.shields.io/badge/Node-%235FA04E?style=for-the-badge&logo=nodedotjs&logoColor=white)

<p align="right"><a href="#tabla-de-contenido">Indice</a></p>

