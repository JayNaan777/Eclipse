package dev.eclipse.live;

/** The numbers a setting can have. The slider moves in steps; a step of 0 means that they are spread out the higher they get. */
record Range(double least, double most, double step) {
    /** The number at a place on the slider, from 0 to 1. */
    double at(double share) {
        if (step > 0) return fit(Math.round((least + (most - least) * share) / step) * step);
        double number = least * Math.pow(most / least, share);
        double digits = Math.pow(10, Math.max(0, Math.floor(Math.log10(number)) - 1));
        return fit(Math.round(number / digits) * digits);
    }

    double share(double number) {
        double share = step > 0 ? (number - least) / (most - least) : Math.log(number / least) / Math.log(most / least);
        return Math.clamp(share, 0, 1);
    }

    /** The nearest number that is allowed: a whole one if the steps are whole, else with up to two decimals. */
    double fit(double number) {
        double exact = Math.clamp(number, least, most);
        return step % 1 == 0 ? Math.rint(exact) : Math.round(exact * 100) / 100.0;
    }

    /** What was typed, such as "15", "-2.5", "2,5" or "100k", or NaN. */
    static double read(String text) {
        boolean below = text.strip().startsWith("-");
        double number = Text.amount(text.replaceFirst("-", "").replaceFirst(",(\\d{1,2})(?!\\d)", ".$1"));
        return number < 0 ? Double.NaN : below ? -number : number;
    }

    static String text(double number) {
        return number == Math.rint(number) ? Long.toString((long) number) : Double.toString(number);
    }
}
