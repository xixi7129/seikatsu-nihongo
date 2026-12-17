"""Render the Japanese lesson audio with the official VOICEVOX Nemo CPU engine.

Run from any directory with Python 3.10+ and ffmpeg on PATH:
    python tools/generate_audio.py --engine PATH/TO/run.exe

The generator accepts the Windows CPU engine from the official 0.26.0 release.
https://github.com/VOICEVOX/voicevox_nemo_engine/releases/tag/0.26.0
The engine runs locally and the finished MP3s are credited to VOICEVOX Nemo.
https://voicevox.hiroshiba.jp/nemo/term/
"""

import argparse
from io import BytesIO
import json
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
import time
from urllib.parse import urlencode
from urllib.request import ProxyHandler, Request, build_opener
import wave


PROJECT = Path(__file__).resolve().parents[1]
ASSETS = PROJECT / "app/src/main/assets"
OTHER_VOICE = 10005  # VOICEVOX Nemo 女声1
LEARNER_VOICE = 10001  # VOICEVOX Nemo 男声1
VOICE_BY_ROLE = {
    "店员": OTHER_VOICE,
    "站务员": OTHER_VOICE,
    "顾客": LEARNER_VOICE,
    "乘客": LEARNER_VOICE,
}
SAMPLE_RATE = 24_000
TURN_GAP_SECONDS = 0.15


def render_all(opener, url, output_dir):
    topics = [
        topic
        for scene in json.loads((ASSETS / "content.json").read_text(encoding="utf-8"))["scenes"]
        for topic in scene["topics"]
    ]
    if len({topic["id"] for topic in topics}) != len(topics):
        raise ValueError("Topic IDs must be unique")

    speech = {}
    for topic in topics:
        question = topic["question"]
        recordings = {
            "dialogue": [(line["ja"], VOICE_BY_ROLE[line["speaker"]]) for line in topic["dialogue"]],
            "prompt": [(question["prompt"], OTHER_VOICE)],
            "answer": [(question["choices"][question["correctIndex"]], LEARNER_VOICE)],
        }
        for kind, lines in recordings.items():
            pcm_lines = []
            for line in lines:
                if line not in speech:
                    speech[line] = synthesize(opener, url, *line)
                pcm_lines.append(speech[line])
            write_mp3(pcm_lines, output_dir / f"{topic['id']}-{kind}.mp3")
        print(f"Rendered {topic['id']}", flush=True)


def synthesize(opener, url, text, style):
    query_params = urlencode({"text": text, "speaker": style})
    with opener.open(Request(f"{url}/audio_query?{query_params}", method="POST"), timeout=40) as response:
        query = json.load(response)
    query.update(outputSamplingRate=SAMPLE_RATE, outputStereo=False, prePhonemeLength=0.10, postPhonemeLength=0.12)
    synthesis = Request(
        f"{url}/synthesis?{urlencode({'speaker': style})}",
        data=json.dumps(query).encode("utf-8"),
        headers={"Content-Type": "application/json"},
    )
    with opener.open(synthesis, timeout=60) as response:
        wav = response.read()
    with wave.open(BytesIO(wav)) as source:
        if (source.getnchannels(), source.getsampwidth(), source.getframerate()) != (1, 2, SAMPLE_RATE):
            raise ValueError(f"Unexpected Nemo audio format for {text!r}")
        pcm = source.readframes(source.getnframes())
        if not pcm or not any(pcm):
            raise ValueError(f"Nemo generated empty or silent audio for {text!r}")
        return pcm


def write_mp3(pcm_lines, destination):
    with BytesIO() as buffer:
        with wave.open(buffer, "wb") as output:
            output.setparams((1, 2, SAMPLE_RATE, 0, "NONE", "not compressed"))
            gap = bytes(round(SAMPLE_RATE * TURN_GAP_SECONDS) * 2)
            output.writeframes(gap.join(pcm_lines))
        wav = buffer.getvalue()
    subprocess.run(
        [
            "ffmpeg", "-hide_banner", "-loglevel", "error", "-nostdin", "-i", "pipe:0",
            "-af", "loudnorm=I=-19:TP=-2:LRA=7", "-map_metadata", "-1",
            "-ac", "1", "-ar", str(SAMPLE_RATE), "-codec:a", "libmp3lame", "-b:a", "64k",
            str(destination),
        ],
        input=wav,
        check=True,
    )


def wait_for_engine(opener, url, process):
    deadline = time.monotonic() + 90
    while time.monotonic() < deadline:
        if process.poll() is not None:
            raise RuntimeError(f"VOICEVOX Nemo exited with code {process.returncode}")
        try:
            with opener.open(f"{url}/speakers", timeout=2) as response:
                styles = {style["id"] for speaker in json.load(response) for style in speaker["styles"]}
        except OSError:
            time.sleep(0.5)
            continue
        if {OTHER_VOICE, LEARNER_VOICE} <= styles:
            return
        raise RuntimeError("The loopback server does not expose the expected VOICEVOX Nemo voices")
    raise TimeoutError("VOICEVOX Nemo did not start within 90 seconds")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--engine", required=True, type=Path, help="Path to the official Nemo engine executable")
    parser.add_argument("--port", type=int, default=50125, help="Unused loopback port for the engine")
    args = parser.parse_args()
    engine = args.engine.resolve(strict=True)
    url = f"http://127.0.0.1:{args.port}"
    opener = build_opener(ProxyHandler({}))
    audio_dir = ASSETS / "audio"
    audio_dir.mkdir(exist_ok=True)

    staging_dir = PROJECT / ".local-tools"
    staging_dir.mkdir(exist_ok=True)
    with TemporaryDirectory(prefix="audio-", dir=staging_dir) as temporary:
        scratch = Path(temporary)
        log_path = scratch / "engine.log"
        with log_path.open("wb") as log:
            process = subprocess.Popen(
                [str(engine), "--host", "127.0.0.1", "--port", str(args.port), "--no-use_gpu"],
                cwd=engine.parent,
                stdout=log,
                stderr=subprocess.STDOUT,
                creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0),
            )
            try:
                wait_for_engine(opener, url, process)
                render_all(opener, url, scratch)
            except Exception:
                print(log_path.read_bytes()[-4000:].decode("utf-8", errors="replace"), flush=True)
                raise
            finally:
                if process.poll() is None:
                    process.terminate()
                    process.wait(timeout=10)
        for clip in scratch.glob("*.mp3"):
            clip.replace(audio_dir / clip.name)


if __name__ == "__main__":
    main()
