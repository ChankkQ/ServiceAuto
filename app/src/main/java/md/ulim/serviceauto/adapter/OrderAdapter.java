package md.ulim.serviceauto.adapter;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.util.List;

import md.ulim.serviceauto.R;
import md.ulim.serviceauto.model.RepairOrder;
import md.ulim.serviceauto.model.ServiceCatalog;

/**
 * Adaptorul care transformă colecția de obiecte RepairOrder
 * în elementele vizuale ale listei (ListView).
 */
public class OrderAdapter extends ArrayAdapter<RepairOrder> {

    private final LayoutInflater inflater;

    public OrderAdapter(@NonNull Context context, @NonNull List<RepairOrder> orders) {
        super(context, R.layout.item_order, orders);
        inflater = LayoutInflater.from(context);
    }

    /** Păstrează referințele la elementele unui rând, ca să nu le căutăm de fiecare dată. */
    private static class ViewHolder {
        ImageView statusImageView;
        TextView clientTextView;
        TextView carTextView;
        TextView dateTextView;
        TextView costTextView;
        TextView statusTextView;
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_order, parent, false);
            holder = new ViewHolder();
            holder.statusImageView = convertView.findViewById(R.id.itemStatusImageView);
            holder.clientTextView = convertView.findViewById(R.id.itemClientTextView);
            holder.carTextView = convertView.findViewById(R.id.itemCarTextView);
            holder.dateTextView = convertView.findViewById(R.id.itemDateTextView);
            holder.costTextView = convertView.findViewById(R.id.itemCostTextView);
            holder.statusTextView = convertView.findViewById(R.id.itemStatusTextView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        RepairOrder order = getItem(position);
        if (order != null) {
            int statusColor = ContextCompat.getColor(getContext(),
                    ServiceCatalog.getStatusColorRes(order.getStatus()));

            holder.statusImageView.setImageResource(ServiceCatalog.getStatusIconRes(order.getStatus()));
            holder.statusImageView.setColorFilter(statusColor);

            String clientText = order.getClientName();
            if (order.isUrgent()) {
                clientText = clientText + "  ⚡";
            }
            holder.clientTextView.setText(clientText);
            holder.carTextView.setText(order.getCarTitle() + " • " + order.getPlateNumber());
            holder.dateTextView.setText("Primit: " + order.getReceiveDate());
            holder.costTextView.setText(ServiceCatalog.formatMoney(order.getTotalCost()));

            holder.statusTextView.setText(order.getStatus());
            // Colorăm fundalul etichetei în culoarea statusului
            GradientDrawable badge = (GradientDrawable) holder.statusTextView.getBackground().mutate();
            badge.setColor(statusColor);
        }
        return convertView;
    }
}
