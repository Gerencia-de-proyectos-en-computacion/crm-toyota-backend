package db.migration;

import com.tricore.crmtoyota.service.CustomerNameFormat;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import java.sql.*;

public class V5__normalize_customer_names extends BaseJavaMigration {
    @Override
    public void migrate(Context context) throws SQLException {
        try (var select = context.getConnection().prepareStatement("SELECT id, full_name, document_type, document_number FROM customers");
             var rows = select.executeQuery();
             var update = context.getConnection().prepareStatement("UPDATE customers SET full_name = ? WHERE id = ?")) {
            while (rows.next()) {
                boolean company = "RUC".equals(rows.getString("document_type")) && rows.getString("document_number").startsWith("20");
                String original = rows.getString("full_name");
                String normalized = CustomerNameFormat.normalize(original, company);
                if (!original.equals(normalized)) {
                    update.setString(1, normalized);
                    update.setLong(2, rows.getLong("id"));
                    update.addBatch();
                }
            }
            update.executeBatch();
        }
    }
}
