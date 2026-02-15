#!/system/bin/sh
# Serial handler for Tank 2 projector - runs as root child process
# Reads hex commands from stdin, writes to /dev/ttyS2, returns hex responses
# Uses cat-in-background approach since dd iflag=nonblock doesn't work on this device
SERIAL=/dev/ttyS2
TMPFILE=/data/local/tmp/ppcp_resp.bin
stty -F $SERIAL 57600 raw -echo 2>/dev/null

while IFS= read -r line; do
    line=$(echo "$line" | tr -d '\r\n ')

    case "$line" in
        PING)
            echo PONG
            ;;
        QUIT)
            echo BYE
            exit 0
            ;;
        "")
            continue
            ;;
        *)
            # Drain stale data from serial buffer (framework poll responses)
            cat $SERIAL > /dev/null 2>/dev/null &
            DRAIN_PID=$!
            sleep 0.15
            kill -9 $DRAIN_PID 2>/dev/null
            wait $DRAIN_PID 2>/dev/null

            # Start response capture BEFORE sending command
            > $TMPFILE
            cat $SERIAL > $TMPFILE 2>/dev/null &
            CAT_PID=$!
            sleep 0.05

            # Decode hex to binary and write to serial port
            printf "$(echo "$line" | sed 's/\(..\)/\\x\1/g')" > $SERIAL

            # Poll for complete PPCP response (up to 2 seconds)
            RESP=""
            for i in 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 17 18 19 20; do
                sleep 0.1
                SIZE=$(wc -c < $TMPFILE 2>/dev/null)
                SIZE=$(echo "$SIZE" | tr -d ' ')
                if [ "${SIZE:-0}" -gt 5 ] 2>/dev/null; then
                    RESP=$(od -A n -t x1 $TMPFILE 2>/dev/null | tr -d ' \n')
                    RLEN=${#RESP}
                    if [ $RLEN -ge 10 ]; then
                        BYTE3=$(echo "$RESP" | cut -c7-8)
                        BYTE4=$(echo "$RESP" | cut -c9-10)
                        B3=$(printf "%d" "0x${BYTE3}" 2>/dev/null || echo 0)
                        B4=$(printf "%d" "0x${BYTE4}" 2>/dev/null || echo 0)
                        PLEN=$(( (B3 % 16) * 256 + B4 ))
                        EXPECTED=$(( (5 + PLEN + 1) * 2 ))
                        if [ $RLEN -ge $EXPECTED ]; then break; fi
                    fi
                fi
            done

            # Stop capture
            kill -9 $CAT_PID 2>/dev/null
            wait $CAT_PID 2>/dev/null

            # Final read if polling didn't capture complete packet
            if [ -z "$RESP" ]; then
                RESP=$(od -A n -t x1 $TMPFILE 2>/dev/null | tr -d ' \n')
            fi

            if [ -z "$RESP" ]; then echo NORESP; else echo "$RESP"; fi
            ;;
    esac
done
