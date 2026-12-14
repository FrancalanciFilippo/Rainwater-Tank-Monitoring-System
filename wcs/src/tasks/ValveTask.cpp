#include "ValveTask.h"
#include "Serial/MsgService.h"

extern State currentState;

ValveTask::ValveTask(int servoPin, int potPin, int lcdAddr, int lcdCols, int lcdRows, int btnPin)
{
    this->servoPin = servoPin;
    this->potPin = potPin;
    this->lcdAddr = lcdAddr;
    this->lcdCols = lcdCols;
    this->lcdRows = lcdRows;
    this->btnPin = btnPin;
    this->percentOpen = 0;
    this->potValue = -1;
}

void ValveTask::init(int period)
{
    Task::init(period);

    potentiometer = new Potentiometer(potPin);
    potentiometer->init();

    servoDoor = new ServoDoor(servoPin);
    servoDoor->init();

    userInterface = new UserInterface(lcdAddr, lcdCols, lcdRows);
    userInterface->init();

    MsgService::init();
    button = new Button(btnPin);
    button->init();
    lastState = UNCONNECTED;
    lastButtonState = HIGH;
    valvePercentOpen = 0;
    setState(currentState);

    updateValve(0);
}

void ValveTask::setState(State newState)
{
    currentState = newState;
    String stateStr;

    switch (currentState)
    {
    case AUTOMATIC:
        stateStr = "AUTOMATIC";
        break;
    case MANUAL:
        stateStr = "MANUAL";
        break;
    case UNCONNECTED:
        stateStr = "UNCONNECTED";
        break;
    }

    userInterface->displayMessage(stateStr, 1);
}

void ValveTask::updateValve(int level)
{
    if (level < 0)
        level = 0;
    if (level > 100)
        level = 100;

    percentOpen = level;
    servoDoor->setAngle(percentOpen);
    userInterface->displayMessage(String(percentOpen) + "%", 2);
    MsgService::sendMsg(Msg(PERCENT, String(percentOpen)));
}

void ValveTask::checkButtonSwitch()
{
    if (button->isPressed() && lastButtonState == HIGH)
    {
        lastButtonState = LOW;

        if (currentState == AUTOMATIC)
        {
            setState(MANUAL);
            MsgService::sendMsg(Msg(SWITCH_STATE, String(MANUAL)));
        }
        else if (currentState == MANUAL)
        {
            setState(AUTOMATIC);
            MsgService::sendMsg(Msg(SWITCH_STATE, String(AUTOMATIC)));
        }
    }
    else if (!button->isPressed() && lastButtonState == LOW)
    {
        lastButtonState = HIGH;
    }
}

void ValveTask::tick()
{
    if (currentState != lastState)
    {
        lastState = currentState;
        setState(currentState);
    }
    

    if (currentState == UNCONNECTED)
        return;

    checkButtonSwitch();

    if (currentState == MANUAL)
    {
        int currentPotVal = potentiometer->readValue();
        if (abs(currentPotVal - this->potValue) > 5)
        {
            this->potValue = currentPotVal;
            int newPercent = map(currentPotVal, 0, 1023, 0, 101);

            if (newPercent != percentOpen && newPercent != valvePercentOpen)
            {
                updateValve(newPercent);
                valvePercentOpen = newPercent;
            }
        }
        else if (valvePercentOpen != percentOpen)
        {
            updateValve(valvePercentOpen);
        }
    }

    if (currentState == AUTOMATIC)
    {
        if (valvePercentOpen == 0 && valvePercentOpen != percentOpen)
            updateValve(0);
        else if (valvePercentOpen == 100 && valvePercentOpen != percentOpen)
            updateValve(100);
        else if (valvePercentOpen == 50 && valvePercentOpen != percentOpen)
            updateValve(50);
    }
}
