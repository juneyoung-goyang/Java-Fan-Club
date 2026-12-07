# ⑤ 서윤채: 테이블·요금·이용 (이용은 최신 10건)
USE dicepos;

SELECT * FROM cafe_table;
SELECT * FROM fee_setting;
SELECT * FROM table_usage ORDER BY usage_id DESC LIMIT 10;
