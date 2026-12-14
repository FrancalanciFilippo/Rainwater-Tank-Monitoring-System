#ifndef SHARED_DATA_H
#define SHARED_DATA_H

enum State {
    AUTOMATIC,
    MANUAL,
    UNCONNECTED
};

extern State currentState;

extern int valvePercentOpen;

#endif