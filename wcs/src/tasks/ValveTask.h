#ifndef VALVE_TASK_H
#define VALVE_TASK_H

#include "Task.h"
#include "Components/ServoDoor.h"
#include "Components/Potentiometer.h"
#include "Components/UserInterface.h"
#include "Components/Button.h"
#include "../sharedData.h"

class ValveTask : public Task
{
private:
    int servoPin;
    int potPin;
    int lcdAddr;
    int lcdCols;
    int lcdRows;
    int btnPin;
    
    int percentOpen;
    int potValue;
    int lastButtonState;
    State lastState;
    
    ServoDoor *servoDoor;
    Potentiometer *potentiometer;
    UserInterface *userInterface;
    Button *button;
    
    void updateValve(int level);
    void checkButtonSwitch();
    void setState(State newState);

public:
    ValveTask(int servoPin, int potPin, int lcdAddr, int lcdCols, int lcdRows, int btnPin);
    void init(int period);
    void tick();
};

#endif
