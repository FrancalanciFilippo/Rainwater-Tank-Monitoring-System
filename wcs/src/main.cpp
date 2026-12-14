#include <Arduino.h>
#include "tasks/ValveTask.h"
#include "tasks/SerialTask.h"
#include "Scheduler.h"
#include "sharedData.h"

#define BUTTON_PIN 4
#define SERVO_PIN 9
#define POT_PIN A0
#define LCD_ADDRESS 0x27
#define LCD_COLUMNS 16
#define LCD_ROWS 2
Scheduler scheduler;

State currentState = UNCONNECTED;
int valvePercentOpen = 0;

void setup() {
  // put your setup code here, to run once:
  ValveTask* valveTask = new ValveTask(SERVO_PIN, POT_PIN, LCD_ADDRESS, LCD_COLUMNS, LCD_ROWS, BUTTON_PIN);
  valveTask->init(150);
  SerialTask* serialTask = new SerialTask();
  serialTask->init(100);
  scheduler.init(100);
  scheduler.addTask(serialTask);
  scheduler.addTask(valveTask);
}
void loop() {
  scheduler.schedule();
}