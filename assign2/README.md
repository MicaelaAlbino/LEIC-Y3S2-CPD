# Instructions to run the project

## Install the Ollama AI Chat Bot

    sudo docker run -d -v ollama:/root/.ollama -p 11434:11434 --name ollama14 ollama/ollama

> To test the Ollama chat bot the following commands can be used:
>
> - sudo docker exec -it ollama14 ollama run llama3
>
> - curl <http://localhost:11434/api/generate> -d '{"model": "llama3", "prompt": "why is the sky blue?" }'

## Compile the project files

    javac -d bin/ src/*.java

## Run the server

To run the server just use the following command:

    sh scripts/run_server.sh <port>

If there is no trustore, our script will automatically create one.

### Client Execution Modes

We provide **two modes** for running the client:

1. **Without certificate (registration only):**

    - Use the script:

    ```bash
    sh scripts/run_client_nocert.sh <host> <port>
    ```

    - This mode allows clients to connect *without a certificate*.  
        The only permitted operation is the `/register` command.

    - During registration, the server will generate an *UUID* for the user, which is bound to their account and used to create a unique client certificate.

    - The user must save this *UUID* locally, as it is required to reconnect securely later.

2. **With certificate (normal usage):**

    - Use the script:

    ```bash
    sh scripts/run_client_cert.sh <uuid> <host> <port>
    ```

    - This mode uses the *UUID* to load the corresponding certificate from disk and connect to the server with that identity.

    - Once connected, the user will have access to normal features: joining rooms, chatting, AI interactions, etc.

---

### Summary

- *Register first using the `nocert` script.*
- *Then always connect with the `cert` script, using the UUID you were given.*

---

## Author(s)

| Name             | Email                |
|------------------|----------------------|
| Gonçalo Moreira  | <up202205521@up.pt>  |
| Micaela Albino   | <up202205527@up.pt>  |
| Miguel Valente   | <up201704608@up.pt>  |

---

*Developed for the CPD (Distributed and Parallel Computation) course at FEUP.*  
*Supervised by Vítor Rodrigues.*