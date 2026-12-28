FROM python:3.12-slim

WORKDIR /srv

COPY server/atlas_server.py .

RUN useradd --create-home atlas

USER atlas

ENV PORT=8080

EXPOSE 8080

CMD ["python", "-u", "atlas_server.py"]
