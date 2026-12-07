# ⑥ 김하진: 주문 (최신 10건)
USE dicepos;

SELECT * FROM orders ORDER BY order_id DESC LIMIT 10;
SELECT * FROM order_detail ORDER BY order_detail_id DESC LIMIT 10;
