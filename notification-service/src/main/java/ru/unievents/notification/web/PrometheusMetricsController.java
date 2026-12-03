package ru.unievents.notification.web;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.FunctionCounter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.distribution.HistogramSnapshot;
import io.micrometer.core.instrument.distribution.ValueAtPercentile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@RestController
public class PrometheusMetricsController {
    private final MeterRegistry meterRegistry;

    public PrometheusMetricsController(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @GetMapping(value = "/actuator/prometheus", produces = "text/plain; version=0.0.4; charset=utf-8")
    public String prometheus() {
        StringBuilder sb = new StringBuilder(16384);
        Set<String> declaredTypes = new HashSet<>();

        for (Meter meter : meterRegistry.getMeters()) {
            String baseName = sanitize(meter.getId().getName());
            String baseUnit = meter.getId().getBaseUnit();
            List<Tag> tags = meter.getId().getTags();

            if (meter instanceof Timer timer) {
                String metricName = baseName.endsWith("_seconds") ? baseName : baseName + "_seconds";
                HistogramSnapshot snap = timer.takeSnapshot();
                for (ValueAtPercentile vp : snap.percentileValues()) {
                    double qVal = vp.value(TimeUnit.SECONDS);
                    if (Double.isFinite(qVal)) {
                        declareType(sb, declaredTypes, metricName, "summary");
                        appendSample(sb, metricName, tags, "quantile", formatQuantile(vp.percentile()), qVal);
                    }
                }
                declareType(sb, declaredTypes, metricName + "_count", "counter");
                appendSample(sb, metricName + "_count", tags, null, null, timer.count());
                declareType(sb, declaredTypes, metricName + "_sum", "counter");
                appendSample(sb, metricName + "_sum", tags, null, null, timer.totalTime(TimeUnit.SECONDS));
                declareType(sb, declaredTypes, metricName + "_max", "gauge");
                appendSample(sb, metricName + "_max", tags, null, null, timer.max(TimeUnit.SECONDS));
            } else if (meter instanceof DistributionSummary summary) {
                String metricName = appendUnitSuffix(baseName, baseUnit);
                declareType(sb, declaredTypes, metricName + "_count", "counter");
                appendSample(sb, metricName + "_count", tags, null, null, summary.count());
                declareType(sb, declaredTypes, metricName + "_sum", "counter");
                appendSample(sb, metricName + "_sum", tags, null, null, summary.totalAmount());
                declareType(sb, declaredTypes, metricName + "_max", "gauge");
                appendSample(sb, metricName + "_max", tags, null, null, summary.max());
            } else if (meter instanceof Counter counter) {
                String metricName = baseName.endsWith("_total") ? baseName : baseName + "_total";
                declareType(sb, declaredTypes, metricName, "counter");
                appendSample(sb, metricName, tags, null, null, counter.count());
            } else if (meter instanceof FunctionCounter fc) {
                String metricName = baseName.endsWith("_total") ? baseName : baseName + "_total";
                double val = fc.count();
                if (Double.isFinite(val)) {
                    declareType(sb, declaredTypes, metricName, "counter");
                    appendSample(sb, metricName, tags, null, null, val);
                }
            } else if (meter instanceof Gauge gauge) {
                double val = gauge.value();
                if (Double.isFinite(val)) {
                    String metricName = appendUnitSuffix(baseName, baseUnit);
                    declareType(sb, declaredTypes, metricName, "gauge");
                    appendSample(sb, metricName, tags, null, null, val);
                }
            }
        }
        return sb.toString();
    }

    private static void declareType(StringBuilder sb, Set<String> declared, String name, String type) {
        if (declared.add(name)) {
            sb.append("# TYPE ").append(name).append(' ').append(type).append('\n');
        }
    }

    private static void appendSample(StringBuilder sb, String name, List<Tag> tags, String extraKey, String extraVal, double value) {
        sb.append(name);
        if (!tags.isEmpty() || extraKey != null) {
            sb.append('{');
            boolean first = true;
            for (Tag tag : tags) {
                if (!first) sb.append(',');
                sb.append(sanitize(tag.getKey())).append("=\"").append(escape(tag.getValue())).append('"');
                first = false;
            }
            if (extraKey != null) {
                if (!first) sb.append(',');
                sb.append(extraKey).append("=\"").append(escape(extraVal)).append('"');
            }
            sb.append('}');
        }
        sb.append(' ').append(value).append('\n');
    }

    private static String appendUnitSuffix(String name, String unit) {
        if ("bytes".equals(unit) && !name.endsWith("_bytes")) {
            return name + "_bytes";
        }
        if ("seconds".equals(unit) && !name.endsWith("_seconds")) {
            return name + "_seconds";
        }
        return name;
    }

    private static String sanitize(String raw) {
        String s = raw.replaceAll("[^a-zA-Z0-9_:]", "_");
        if (!s.isEmpty() && Character.isDigit(s.charAt(0))) {
            return "_" + s;
        }
        return s;
    }

    private static String escape(String v) {
        return v.replace("\\", "\\\\").replace("\n", "\\n").replace("\"", "\\\"");
    }

    private static String formatQuantile(double q) {
        if (Math.abs(q - 0.5) < 1e-6) return "0.5";
        if (Math.abs(q - 0.95) < 1e-6) return "0.95";
        if (Math.abs(q - 0.99) < 1e-6) return "0.99";
        return String.format(Locale.ROOT, "%.2f", q);
    }
}
