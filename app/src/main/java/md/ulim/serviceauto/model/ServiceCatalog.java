package md.ulim.serviceauto.model;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import md.ulim.serviceauto.R;

/**
 * Datele de referință ale service-ului auto: lista serviciilor și prețurile lor,
 * mărcile de automobile, tipurile de combustibil și statusurile comenzii.
 * Tot aici se află calculul costului total al reparației.
 */
public final class ServiceCatalog {

    // ---------- Serviciile oferite și prețul lor (MDL) ----------
    public static final String[] SERVICE_NAMES = {
            "Diagnoză computerizată",
            "Schimb ulei și filtre",
            "Reparație frâne",
            "Reparație suspensie",
            "Lucrări electrice",
            "Geometria roților",
            "Încărcare climatizare",
            "Tinichigerie și vopsire"
    };

    public static final double[] SERVICE_PRICES = {
            300, 650, 1200, 1800, 900, 400, 700, 3500
    };

    // ---------- Mărcile de automobile pentru Spinner ----------
    public static final String[] CAR_BRANDS = {
            "Dacia", "Toyota", "Volkswagen", "BMW", "Mercedes-Benz",
            "Renault", "Skoda", "Hyundai", "Ford", "Altă marcă"
    };

    // ---------- Tipurile de combustibil (RadioGroup) ----------
    public static final String FUEL_PETROL = "Benzină";
    public static final String FUEL_DIESEL = "Diesel";
    public static final String FUEL_HYBRID = "Hibrid";
    public static final String FUEL_ELECTRIC = "Electric";

    // ---------- Statusurile comenzii ----------
    public static final String STATUS_RECEIVED = "Primit";
    public static final String STATUS_IN_PROGRESS = "În lucru";
    public static final String STATUS_DONE = "Finalizat";
    public static final String[] STATUSES = {STATUS_RECEIVED, STATUS_IN_PROGRESS, STATUS_DONE};

    // ---------- Reguli de calcul ----------
    /** Adaos pentru comenzile urgente: +20%. */
    public static final double URGENT_SURCHARGE = 0.20;
    /** Reducerea maximă care poate fi acordată clientului, în procente. */
    public static final int MAX_DISCOUNT = 20;

    public static final String DATE_PATTERN = "dd.MM.yyyy";

    private ServiceCatalog() {
        // Clasă utilitară, nu se creează obiecte
    }

    /** Returnează prețul unui serviciu după denumire sau 0, dacă serviciul nu există. */
    public static double getServicePrice(String serviceName) {
        for (int i = 0; i < SERVICE_NAMES.length; i++) {
            if (SERVICE_NAMES[i].equals(serviceName)) {
                return SERVICE_PRICES[i];
            }
        }
        return 0;
    }

    /** Suma prețurilor serviciilor selectate. */
    public static double calculateServicesSum(List<String> serviceNames) {
        double sum = 0;
        for (String name : serviceNames) {
            sum += getServicePrice(name);
        }
        return sum;
    }

    /**
     * CALCULUL INDICATORULUI SPECIFIC DOMENIULUI – costul total al reparației.
     * total = (servicii + piese) × (1 + 20%, dacă e urgentă) × (1 − reducere%)
     */
    public static double calculateTotal(double servicesSum, double partsCost,
                                        boolean urgent, int discountPercent) {
        double total = servicesSum + partsCost;
        if (urgent) {
            total = total * (1 + URGENT_SURCHARGE);
        }
        total = total * (100 - discountPercent) / 100.0;
        // Rotunjire până la 2 zecimale
        return Math.round(total * 100) / 100.0;
    }

    /** Formatează o sumă de bani, ex.: "1 250,00 MDL". */
    public static String formatMoney(double value) {
        return String.format(Locale.getDefault(), "%,.2f MDL", value);
    }

    /** Transformă data din text în obiect Date (pentru sortare); null la eroare. */
    public static Date parseDate(String text) {
        try {
            return new SimpleDateFormat(DATE_PATTERN, Locale.getDefault()).parse(text);
        } catch (ParseException | NullPointerException e) {
            return null;
        }
    }

    public static String formatDate(Date date) {
        return new SimpleDateFormat(DATE_PATTERN, Locale.getDefault()).format(date);
    }

    /** Culoarea asociată fiecărui status (resursă din colors.xml). */
    public static int getStatusColorRes(String status) {
        if (STATUS_DONE.equals(status)) {
            return R.color.status_done;
        } else if (STATUS_IN_PROGRESS.equals(status)) {
            return R.color.status_in_progress;
        }
        return R.color.status_received;
    }

    /** Pictograma asociată fiecărui status (resursă din drawable). */
    public static int getStatusIconRes(String status) {
        if (STATUS_DONE.equals(status)) {
            return R.drawable.ic_status_done;
        } else if (STATUS_IN_PROGRESS.equals(status)) {
            return R.drawable.ic_status_in_progress;
        }
        return R.drawable.ic_status_received;
    }

    /** Poziția statusului în tabloul STATUSES (pentru dialogul de alegere). */
    public static int indexOfStatus(String status) {
        for (int i = 0; i < STATUSES.length; i++) {
            if (STATUSES[i].equals(status)) {
                return i;
            }
        }
        return 0;
    }
}
