package org.project.threshold.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.project.alarm.service.AlarmService;
import org.project.catalog.model.Device;
import org.project.enums.Operator;
import org.project.enums.Severity;
import org.project.metric.model.MetricType;
import org.project.threshold.model.ThresholdRule;
import org.project.threshold.repository.ThresholdRuleRepository;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ThresholdEngineServiceTest {

  @Mock
  private ThresholdRuleRepository ruleRepository;

  @Mock
  private AlarmService alarmService;

  @InjectMocks
  private ThresholdEngineService engine;

  @Test
  void evaluate_ShouldOpenAlarm_WhenValueExceedsThreshold() {
    // Given
    Device device = new Device();
    device.setId(1L);
    MetricType metricType = new MetricType();
    metricType.setId(1L);
    metricType.setCode("CPU_LOAD");

    ThresholdRule rule = new ThresholdRule();
    rule.setId(1L);
    rule.setComparator(Operator.GT);
    rule.setNumericValue(new BigDecimal("80"));
    rule.setSeverity(Severity.CRITICAL);

    when(ruleRepository.findByMetricTypeIdAndEnabledTrue(1L)).thenReturn(List.of(rule));

    // When: значение 85 > 80
    engine.evaluate(device, metricType, new BigDecimal("85"), null, null);

    // Then: аларм создан
    verify(alarmService, times(1)).openAlarm(
            eq(device), eq(metricType), eq(rule), anyString());
    verify(alarmService, never()).resolveByRule(anyLong(), anyLong());
  }

  @Test
  void evaluate_ShouldResolveAlarm_WhenValueReturnsToNormal() {
    // Given
    Device device = new Device();
    device.setId(1L);
    MetricType metricType = new MetricType();
    metricType.setId(1L);
    metricType.setCode("CPU_LOAD");

    ThresholdRule rule = new ThresholdRule();
    rule.setId(1L);
    rule.setComparator(Operator.GT);
    rule.setNumericValue(new BigDecimal("80"));

    when(ruleRepository.findByMetricTypeIdAndEnabledTrue(1L)).thenReturn(List.of(rule));

    // When: значение 50 < 80 (в норме)
    engine.evaluate(device, metricType, new BigDecimal("50"), null, null);

    // Then: аларм закрыт
    verify(alarmService, times(1)).resolveByRule(1L, 1L);
    verify(alarmService, never()).openAlarm(any(), any(), any(), anyString());
  }

  @Test
  void evaluate_ShouldNotDoAnything_WhenNoRules() {
    // Given
    Device device = new Device();
    device.setId(1L);
    MetricType metricType = new MetricType();
    metricType.setId(1L);

    when(ruleRepository.findByMetricTypeIdAndEnabledTrue(1L)).thenReturn(List.of());

    // When
    engine.evaluate(device, metricType, new BigDecimal("85"), null, null);

    // Then
    verify(alarmService, never()).openAlarm(any(), any(), any(), anyString());
    verify(alarmService, never()).resolveByRule(anyLong(), anyLong());
  }
}