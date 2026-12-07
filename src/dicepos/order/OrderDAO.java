package dicepos.order;

import dicepos.common.DBUtil;
import dicepos.menu.MenuDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// orders·order_detail 테이블 (⑥ 김하진)
public class OrderDAO {
    final MenuDAO menuDAO = new MenuDAO();

    public List<OrderDetailDTO> findDetailsByUsage(int usageId) throws SQLException {
        String sql = "SELECT d.order_detail_id, d.order_id, d.menu_id, d.qty, d.unit_price, d.subtotal, m.name FROM orders o"
                   + " JOIN order_detail d ON d.order_id = o.order_id"
                   + " JOIN menu m ON m.menu_id = d.menu_id"
                   + " WHERE o.usage_id = ? ORDER BY d.order_detail_id";
        List<OrderDetailDTO> list = new ArrayList<>();
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, usageId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new OrderDetailDTO(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getInt(4),
                            rs.getInt(5), rs.getInt(6), rs.getString(7)));
                }
            }
        }
        return list;
    }

    public List<Object[]> findLinesByUsage(int usageId) throws SQLException {
        String sql = "SELECT d.order_detail_id, m.name, d.qty, d.unit_price, d.subtotal, o.channel, o.status, o.order_time, o.order_id"
                   + " FROM orders o JOIN order_detail d ON d.order_id = o.order_id JOIN menu m ON m.menu_id = d.menu_id"
                   + " WHERE o.usage_id = ? ORDER BY d.order_detail_id";
        List<Object[]> list = new ArrayList<>();
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, usageId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Object[] {rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4), rs.getInt(5),
                            rs.getString(6), rs.getString(7), rs.getObject(8, LocalDateTime.class), rs.getInt(9)});
                }
            }
        }
        return list;
    }

    public int totalByUsage(int usageId) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE usage_id = ?")) {
            ps.setInt(1, usageId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // 주문 저장 (트랜잭션: 주문 + 상세 + 재고)
    public void saveOrder(int usageId, Integer staffId, String channel, String status, List<CartItem> items) throws SQLException {
        Connection con = DBUtil.getConnection();
        try {
            con.setAutoCommit(false);
            checkUsing(con, usageId);
            int orderId;
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO orders (usage_id, staff_id, channel, order_time, total_amount, status) VALUES (?, ?, ?, NOW(), 0, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, usageId);
                if (staffId == null) ps.setNull(2, Types.INTEGER);
                else ps.setInt(2, staffId);
                ps.setString(3, channel);
                ps.setString(4, status);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    orderId = keys.getInt(1);
                }
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO order_detail (order_id, menu_id, qty, unit_price, subtotal)"
                    + " SELECT ?, menu_id, ?, price, price * ? FROM menu WHERE menu_id = ?")) {
                for (CartItem item : items) {
                    ps.setInt(1, orderId);
                    ps.setInt(2, item.getQty());
                    ps.setInt(3, item.getQty());
                    ps.setInt(4, item.getMenuId());
                    ps.executeUpdate();
                    menuDAO.decreaseStock(con, item.getMenuId(), item.getQty());
                }
            }
            updateOrderTotal(con, orderId);
            con.commit();
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
            con.close();
        }
    }

    // 이미 결제된 이용 건에는 주문하지 않는다
    void checkUsing(Connection con, int usageId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT status FROM table_usage WHERE usage_id = ?")) {
            ps.setInt(1, usageId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !"이용중".equals(rs.getString(1))) {
                    throw new SQLException("이용 중인 테이블이 아닙니다. 결제가 끝났는지 확인하세요.");
                }
            }
        }
    }

    // 수량 변경 (트랜잭션)
    public void changeQty(int orderDetailId, int newQty) throws SQLException {
        Connection con = DBUtil.getConnection();
        try {
            con.setAutoCommit(false);
            int[] d = findDetail(con, orderDetailId);
            checkUsing(con, d[3]);
            int diff = newQty - d[2];
            if (diff > 0) menuDAO.decreaseStock(con, d[1], diff);
            if (diff < 0) menuDAO.increaseStock(con, d[1], -diff);
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE order_detail SET qty = ?, subtotal = unit_price * ? WHERE order_detail_id = ?")) {
                ps.setInt(1, newQty);
                ps.setInt(2, newQty);
                ps.setInt(3, orderDetailId);
                ps.executeUpdate();
            }
            updateOrderTotal(con, d[0]);
            con.commit();
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
            con.close();
        }
    }

    // 선택 취소 (트랜잭션)
    public void cancelDetail(int orderDetailId) throws SQLException {
        Connection con = DBUtil.getConnection();
        try {
            con.setAutoCommit(false);
            int[] d = findDetail(con, orderDetailId);
            checkUsing(con, d[3]);
            deleteDetail(con, orderDetailId, d);
            con.commit();
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
            con.close();
        }
    }

    // 전체 취소 (트랜잭션)
    public void cancelAll(int usageId) throws SQLException {
        Connection con = DBUtil.getConnection();
        try {
            con.setAutoCommit(false);
            checkUsing(con, usageId);
            List<Integer> detailIds = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT d.order_detail_id FROM order_detail d JOIN orders o ON o.order_id = d.order_id WHERE o.usage_id = ?")) {
                ps.setInt(1, usageId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) detailIds.add(rs.getInt(1));
                }
            }
            for (int id : detailIds) {
                deleteDetail(con, id, findDetail(con, id));
            }
            con.commit();
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
            con.close();
        }
    }

    int[] findDetail(Connection con, int orderDetailId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT d.order_id, d.menu_id, d.qty, o.usage_id FROM order_detail d JOIN orders o ON o.order_id = d.order_id"
                + " WHERE d.order_detail_id = ?")) {
            ps.setInt(1, orderDetailId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("이미 취소된 주문입니다. 화면을 새로 고치세요.");
                return new int[] {rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getInt(4)};
            }
        }
    }

    void deleteDetail(Connection con, int orderDetailId, int[] d) throws SQLException {
        menuDAO.increaseStock(con, d[1], d[2]);
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM order_detail WHERE order_detail_id = ?")) {
            ps.setInt(1, orderDetailId);
            ps.executeUpdate();
        }
        // 상세가 남으면 합계만 다시 계산, 없으면 주문도 지운다
        try (PreparedStatement ps = con.prepareStatement(
                "DELETE FROM orders WHERE order_id = ? AND NOT EXISTS (SELECT 1 FROM order_detail WHERE order_id = ?)")) {
            ps.setInt(1, d[0]);
            ps.setInt(2, d[0]);
            ps.executeUpdate();
        }
        updateOrderTotal(con, d[0]);
    }

    void updateOrderTotal(Connection con, int orderId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE orders SET total_amount = (SELECT COALESCE(SUM(subtotal), 0) FROM order_detail WHERE order_id = ?)"
                + " WHERE order_id = ?")) {
            ps.setInt(1, orderId);
            ps.setInt(2, orderId);
            ps.executeUpdate();
        }
    }

    public int countCooking() throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM orders WHERE status = '조리중'");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public List<Object[]> findToday() throws SQLException {
        String sql = "SELECT o.order_id, o.channel, t.table_name, o.order_time,"
                   + " GROUP_CONCAT(CONCAT(m.name, ' x', d.qty) ORDER BY d.order_detail_id SEPARATOR ', '), o.total_amount, o.status"
                   + " FROM orders o JOIN table_usage u ON u.usage_id = o.usage_id JOIN cafe_table t ON t.table_no = u.table_no"
                   + " JOIN order_detail d ON d.order_id = o.order_id JOIN menu m ON m.menu_id = d.menu_id"
                   + " WHERE DATE(o.order_time) = CURDATE()"
                   + " GROUP BY o.order_id, o.channel, t.table_name, o.order_time, o.total_amount, o.status"
                   + " ORDER BY (o.status = '조리중') DESC, o.order_id";
        List<Object[]> list = new ArrayList<>();
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Object[] {rs.getInt(1), rs.getString(2), rs.getString(3), rs.getObject(4, LocalDateTime.class),
                        rs.getString(5), rs.getInt(6), rs.getString(7)});
            }
        }
        return list;
    }

    public void markReady(int orderId) throws SQLException {
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE orders SET status = '조리완료' WHERE order_id = ? AND status = '조리중'")) {
            ps.setInt(1, orderId);
            if (ps.executeUpdate() == 0) throw new SQLException("이미 호출한 주문입니다. 화면을 새로 고치세요.");
        }
    }

    public List<Object[]> findReady(int usageId) throws SQLException {
        List<Object[]> list = new ArrayList<>();
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT order_id, channel FROM orders WHERE usage_id = ? AND status = '조리완료' ORDER BY order_id")) {
            ps.setInt(1, usageId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(new Object[] {rs.getInt(1), rs.getString(2)});
            }
        }
        return list;
    }
}
