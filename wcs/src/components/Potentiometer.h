#ifndef POTENTIOMETER_H
#define POTENTIOMETER_H

#include <Arduino.h>

class Potentiometer {
public:
    Potentiometer(int pin);
    void init();
    int readValue();
private:
    int pin;
};

#endif