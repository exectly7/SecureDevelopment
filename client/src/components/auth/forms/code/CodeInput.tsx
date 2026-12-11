import {type KeyboardEvent, type ChangeEvent, type Dispatch, type SetStateAction, useRef, useEffect} from "react";
import "./CodeInput.css";

export type CodeInputProps = {
    digits: string[],
    setDigits: Dispatch<SetStateAction<string[]>>,
};

// using regex to test if input is digit
function isDigit(s: string) {
    return /^[0-9]?$/.test(s);
}

// TODO: refactor and create hook for event handling
export default function CodeInput({digits, setDigits}: CodeInputProps) {
    const refs = useRef<Array<HTMLInputElement | null>>([]);

    useEffect(() => {
        refs.current[0]?.focus();

        return () => {};
    }, [])

    let inputs = digits.map((digit, i) => (
        <input
            className="code-input__input"
            ref={(element) => {
                refs.current[i] = element;
            }}
            key={i}
            maxLength={1}
            type="text"
            inputMode="numeric"
            value={digit}
            onChange={(e) => {
                handleInput(i, e);
            }}
            onKeyDown={(e) => {
                handleKeyDown(i, e);
            }}
            onFocus={(event) => event.currentTarget.select()}
        />
    ));

    function handleKeyDown(index: number, event: KeyboardEvent<HTMLInputElement>) {
        let nextIndex = index;

        if (event.key === "ArrowLeft") {
            nextIndex = index - 1;
        } else if (event.key === "ArrowRight") {
            nextIndex = index + 1;
        } else if (event.key === "Backspace" && event.currentTarget.value === "") {
            nextIndex = index - 1;
        }

        if (nextIndex === index || nextIndex < 0 || nextIndex >= digits.length) {
            return;
        }

        event.preventDefault();
        refs.current[nextIndex]?.focus();
    }

    function handleInput(index: number, e: ChangeEvent<HTMLInputElement>) {
        const value = e.target.value;
        if (!isDigit(value)) {
            return;
        }

        // todo: check whats better
        // setDigits([...digits.splice(0, index), data, ...digits.splice(index + 1, digits.length)]);
        setDigits(previous => previous.map((digit, i) => i === index ? value : digit));

        if (value !== "") {
            refs.current[index + 1]?.focus();
        }
    }

    return (
        <div className="code-input__wrapper">
            {inputs}
        </div>
    )
}
