-- BotaniX AR SQLite Database Schema
-- Automatically created and initialized on first application launch.

PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS plant_categories (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE,
    description TEXT NOT NULL,
    icon_name TEXT DEFAULT 'leaf'
);

CREATE TABLE IF NOT EXISTS plants (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    common_name TEXT NOT NULL,
    scientific_name TEXT NOT NULL,
    category_id INTEGER NOT NULL,
    description TEXT NOT NULL,
    habitat TEXT NOT NULL,
    uses TEXT NOT NULL,
    image_path TEXT NOT NULL,
    marker_code TEXT NOT NULL UNIQUE,
    model_reference TEXT NOT NULL,
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (category_id) REFERENCES plant_categories(id) ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS plant_parts (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    plant_id INTEGER,
    part_type TEXT NOT NULL,
    title TEXT NOT NULL,
    function_summary TEXT NOT NULL,
    detailed_description TEXT NOT NULL,
    illustration_path TEXT,
    FOREIGN KEY (plant_id) REFERENCES plants(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS learning_modules (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    order_index INTEGER NOT NULL UNIQUE,
    title TEXT NOT NULL,
    topic_key TEXT NOT NULL UNIQUE,
    summary TEXT NOT NULL,
    objectives TEXT NOT NULL,
    content_body TEXT NOT NULL,
    key_points TEXT NOT NULL,
    related_part_type TEXT NOT NULL,
    related_model_ref TEXT NOT NULL,
    completed INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS quiz_questions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    question_text TEXT NOT NULL,
    category TEXT NOT NULL,
    difficulty TEXT NOT NULL,
    explanation TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS quiz_options (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    question_id INTEGER NOT NULL,
    option_index INTEGER NOT NULL,
    option_text TEXT NOT NULL,
    is_correct INTEGER NOT NULL DEFAULT 0,
    FOREIGN KEY (question_id) REFERENCES quiz_questions(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS quiz_results (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    student_name TEXT NOT NULL,
    topic_filter TEXT NOT NULL,
    total_questions INTEGER NOT NULL,
    correct_answers INTEGER NOT NULL,
    score_percentage REAL NOT NULL,
    taken_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS activity_history (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    activity_type TEXT NOT NULL,
    description TEXT NOT NULL,
    related_entity TEXT,
    timestamp TEXT NOT NULL DEFAULT (datetime('now'))
);
