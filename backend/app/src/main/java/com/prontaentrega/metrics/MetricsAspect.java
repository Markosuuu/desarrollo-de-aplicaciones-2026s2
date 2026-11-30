package com.prontaentrega.metrics;

import com.prontaentrega.metrics.metricstypes.CountedOperation;
import com.prontaentrega.metrics.metricstypes.PageView;
import com.prontaentrega.metrics.metricstypes.TimedOperation;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class MetricsAspect {

    private final MeterRegistry meterRegistry;

    public MetricsAspect(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @Around("@annotation(timedOperation)")
    public Object medirTiempo(
            ProceedingJoinPoint joinPoint,
            TimedOperation timedOperation
    ) throws Throwable {

        Timer.Sample sample = Timer.start(meterRegistry);

        try {
            return joinPoint.proceed();
        } finally {
            sample.stop(
                    Timer.builder(timedOperation.value())
                            .register(meterRegistry)
            );
        }
    }

    @AfterReturning("@annotation(countedOperation)")
    public void contarOperacion(CountedOperation countedOperation) {

        Counter.builder(countedOperation.value())
                .register(meterRegistry)
                .increment();
    }

    @AfterReturning("@annotation(pageView)")
    public void registrarPageView(PageView pageView) {

        Counter.builder("frontend.page.views")
                .tag("page", pageView.value())
                .description("Cantidad de interacciones con la página del frontend")
                .register(meterRegistry)
                .increment();
    }
}
