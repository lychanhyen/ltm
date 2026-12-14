-- =========================================================
--  P0 migration: cho phep player_answers.question_id = NULL
--  Ly do: bo cau hoi du phong khong co trong bang questions (id = 0),
--  truoc day gay loi khoa ngoai va lam mat toan bo dap an cua tran.
--  Chay 1 lan tren database dang co:
--      mysql -u root --protocol=tcp -h 127.0.0.1 quiz_game < sql/migrate-p0.sql
-- =========================================================
USE quiz_game;

ALTER TABLE player_answers
    MODIFY question_id INT NULL;
